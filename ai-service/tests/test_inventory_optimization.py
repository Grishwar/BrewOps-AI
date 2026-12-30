
import unittest
from datetime import date
from decimal import Decimal

from app.inventory_optimization import optimize_inventory
from app.inventory_schemas import (
    DailyConsumptionRecord,
    InventoryStockItem,
    InventoryOptimizationRequest,
)


class InventoryOptimizationTests(unittest.TestCase):

    def create_consumption(
        self,
        branch_id=1,
        ingredient_id=1,
        quantity="10",
        consumption_date=date(2026, 1, 1),
    ):
        return DailyConsumptionRecord(
            branch_id=branch_id,
            branch_name=f"Branch {branch_id}",
            ingredient_id=ingredient_id,
            ingredient_name=f"Ingredient {ingredient_id}",
            unit="GRAM",
            consumption_date=consumption_date,
            quantity=Decimal(quantity),
        )

    def create_inventory(
        self,
        branch_id=1,
        ingredient_id=1,
        available="100",
        minimum="20",
    ):
        return InventoryStockItem(
            branch_id=branch_id,
            branch_name=f"Branch {branch_id}",
            ingredient_id=ingredient_id,
            ingredient_name=f"Ingredient {ingredient_id}",
            unit="GRAM",
            available_quantity=Decimal(available),
            minimum_stock_level=Decimal(minimum),
        )

    def create_request(
        self,
        consumption_records,
        inventory_items,
        history_days=30,
        forecast_days=7,
        coverage=False,
    ):
        return InventoryOptimizationRequest(
            history_days=history_days,
            forecast_days=forecast_days,
            daily_coverage_complete=coverage,
            consumption_records=consumption_records,
            inventory_items=inventory_items,
        )

    # Test 1: Incomplete coverage must withhold forecasts.
    def test_incomplete_coverage_withholds_forecasts(self):
        request = self.create_request(
            consumption_records=[
                self.create_consumption(quantity="100")
            ],
            inventory_items=[self.create_inventory()],
            coverage=False,
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertFalse(response.daily_coverage_complete)
        self.assertEqual(result.consumption_days, 1)
        self.assertIsNone(result.predicted_consumption)
        self.assertIsNone(result.estimated_days_until_stockout)
        self.assertIsNone(result.recommended_reorder_quantity)
        self.assertEqual(result.stock_status, "INSUFFICIENT_DATA")
        self.assertEqual(result.data_quality, "INCOMPLETE_COVERAGE")

    # Test 2: Complete coverage calculates predicted consumption.
    def test_complete_coverage_calculates_forecast(self):
        records = [
            self.create_consumption(
                quantity="300",
                consumption_date=date(2026, 1, 1),
            )
        ]

        request = self.create_request(
            consumption_records=records,
            inventory_items=[self.create_inventory()],
            history_days=30,
            forecast_days=7,
            coverage=True,
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(
            result.predicted_consumption,
            Decimal("70.000"),
        )
        self.assertEqual(result.data_quality, "SUFFICIENT")

    # Test 3: Reorder quantity is calculated correctly.
    def test_reorder_quantity_calculation(self):
        request = self.create_request(
            consumption_records=[
                self.create_consumption(quantity="300")
            ],
            inventory_items=[
                self.create_inventory(
                    available="50",
                    minimum="20",
                )
            ],
            history_days=30,
            forecast_days=7,
            coverage=True,
        )

        response = optimize_inventory(request)
        result = response.results[0]

        # Forecast: 300 / 30 * 7 = 70
        # Reorder: 70 + 20 - 50 = 40
        self.assertEqual(
            result.recommended_reorder_quantity,
            Decimal("40.000"),
        )

    # Test 4: No consumption history must be identified.
    def test_no_consumption_history(self):
        request = self.create_request(
            consumption_records=[],
            inventory_items=[self.create_inventory()],
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(result.consumption_days, 0)
        self.assertEqual(result.recorded_consumption, Decimal("0.000"))
        self.assertEqual(result.data_quality, "NO_HISTORY")
        self.assertEqual(result.stock_status, "INSUFFICIENT_DATA")
        self.assertIsNone(result.predicted_consumption)

    # Test 5: Zero available stock must be identified.
    def test_zero_available_stock(self):
        request = self.create_request(
            consumption_records=[],
            inventory_items=[
                self.create_inventory(
                    available="0",
                    minimum="20",
                )
            ],
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(result.stock_status, "OUT_OF_STOCK")
        self.assertEqual(result.data_quality, "NO_HISTORY")

    # Test 6: Low stock takes priority over incomplete coverage.
    def test_low_stock_with_incomplete_coverage(self):
        request = self.create_request(
            consumption_records=[
                self.create_consumption(quantity="10")
            ],
            inventory_items=[
                self.create_inventory(
                    available="10",
                    minimum="20",
                )
            ],
            coverage=False,
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(result.stock_status, "LOW_STOCK")
        self.assertEqual(result.data_quality, "INCOMPLETE_COVERAGE")
        self.assertIsNone(result.recommended_reorder_quantity)

    # Test 7: Healthy stock requires complete coverage.
    def test_healthy_stock_with_complete_coverage(self):
        request = self.create_request(
            consumption_records=[
                self.create_consumption(quantity="30")
            ],
            inventory_items=[
                self.create_inventory(
                    available="1000",
                    minimum="100",
                )
            ],
            coverage=True,
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(result.stock_status, "HEALTHY")
        self.assertEqual(result.data_quality, "SUFFICIENT")

    # Test 8: Multiple records on the same date are aggregated.
    def test_same_date_consumption_is_aggregated(self):
        records = [
            self.create_consumption(
                quantity="5",
                consumption_date=date(2026, 1, 1),
            ),
            self.create_consumption(
                quantity="7",
                consumption_date=date(2026, 1, 1),
            ),
        ]

        request = self.create_request(
            consumption_records=records,
            inventory_items=[self.create_inventory()],
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(result.recorded_consumption, Decimal("12.000"))
        self.assertEqual(result.consumption_days, 1)
        self.assertEqual(
            result.average_consumption_per_recorded_day,
            Decimal("12.000"),
        )

    # Test 9: Branches and ingredients are calculated independently.
    def test_branch_and_ingredient_isolation(self):
        records = [
            self.create_consumption(
                branch_id=1,
                ingredient_id=1,
                quantity="100",
            ),
            self.create_consumption(
                branch_id=2,
                ingredient_id=1,
                quantity="200",
            ),
        ]

        inventory = [
            self.create_inventory(branch_id=1, ingredient_id=1),
            self.create_inventory(branch_id=2, ingredient_id=1),
        ]

        request = self.create_request(
            consumption_records=records,
            inventory_items=inventory,
        )

        response = optimize_inventory(request)

        self.assertEqual(len(response.results), 2)
        self.assertEqual(
            response.results[0].recorded_consumption,
            Decimal("100.000"),
        )
        self.assertEqual(
            response.results[1].recorded_consumption,
            Decimal("200.000"),
        )

    # Test 10: Decimal calculations use three decimal places.
    def test_decimal_rounding(self):
        records = [
            self.create_consumption(
                quantity="1",
                consumption_date=date(2026, 1, 1),
            ),
            self.create_consumption(
                quantity="2",
                consumption_date=date(2026, 1, 2),
            ),
            self.create_consumption(
                quantity="3",
                consumption_date=date(2026, 1, 3),
            ),
        ]

        request = self.create_request(
            consumption_records=records,
            inventory_items=[self.create_inventory()],
        )

        response = optimize_inventory(request)
        result = response.results[0]

        self.assertEqual(
            result.average_consumption_per_recorded_day,
            Decimal("2.000"),
        )

    # Test 11: Negative consumption must be rejected by the schema.
    def test_negative_consumption_is_rejected(self):
        with self.assertRaises(ValueError):
            self.create_consumption(quantity="-10")


if __name__ == "__main__":
    unittest.main()
