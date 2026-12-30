
import unittest
from datetime import date, datetime, timedelta
from unittest.mock import patch
from zoneinfo import ZoneInfo

from app.product_demand_forecasting import (
    classify_demand,
    forecast_product,
    forecast_product_demand,
    get_next_forecast_date,
)
from app.product_demand_schemas import (
    ProductDemandForecastRequest,
    ProductDemandRecord,
)


class ProductDemandForecastingTests(unittest.TestCase):

    def create_records(
        self,
        quantities,
        start_date=date(2026, 1, 1),
        day_gap=1,
    ):
        records = []

        for index, quantity in enumerate(quantities):
            records.append(
                ProductDemandRecord(
                    branch_id=1,
                    branch_name="Test Branch",
                    product_id=101,
                    product_name="Test Cappuccino",
                    demand_date=(
                        start_date
                        + timedelta(days=index * day_gap)
                    ),
                    quantity_sold=quantity,
                )
            )

        return records

    def create_request(self, records, forecast_days=7):
        return ProductDemandForecastRequest(
            history_days=90,
            forecast_days=forecast_days,
            demand_records=records,
        )

    # Test 1: Exactly 14 recorded days should be eligible.
    def test_exactly_14_recorded_days_is_eligible(self):
        records = self.create_records([5] * 14)

        response = forecast_product_demand(
            self.create_request(records)
        )

        result = response.results[0]

        self.assertEqual(result.recorded_days, 14)
        self.assertIsNotNone(result.predicted_daily_demand)
        self.assertIsNotNone(result.predicted_total_demand)
        self.assertEqual(result.data_quality, "SUFFICIENT")
        self.assertEqual(response.forecasted_products, 1)

    # Test 2: Fewer than 14 recorded days should be ineligible.
    def test_fewer_than_14_days_is_ineligible(self):
        records = self.create_records([5] * 13)

        response = forecast_product_demand(
            self.create_request(records)
        )

        result = response.results[0]

        self.assertEqual(result.recorded_days, 13)
        self.assertIsNone(result.predicted_daily_demand)
        self.assertIsNone(result.predicted_total_demand)
        self.assertEqual(
            result.demand_level,
            "INSUFFICIENT_DATA",
        )
        self.assertEqual(
            result.data_quality,
            "INSUFFICIENT_DATA",
        )
        self.assertEqual(response.insufficient_data_products, 1)

    # Test 3: Consistent demand should produce a stable forecast.
    def test_consistent_demand_produces_stable_forecast(self):
        records = self.create_records([5] * 14)

        response = forecast_product_demand(
            self.create_request(records, forecast_days=7)
        )

        result = response.results[0]

        self.assertEqual(
            result.predicted_daily_demand,
            [5.0] * 7,
        )
        self.assertEqual(result.predicted_total_demand, 35.0)

    # Test 4: Increasing recent demand should affect the forecast.
    def test_increasing_recent_demand_affects_forecast(self):
        constant_records = self.create_records([5] * 14)

        increasing_records = self.create_records(
            [2, 2, 2, 2, 2, 2, 2, 8, 8, 8, 8, 8, 8, 8]
        )

        constant_response = forecast_product_demand(
            self.create_request(constant_records)
        )

        increasing_response = forecast_product_demand(
            self.create_request(increasing_records)
        )

        constant_forecast = (
            constant_response.results[0].predicted_total_demand
        )

        increasing_forecast = (
            increasing_response.results[0].predicted_total_demand
        )

        self.assertGreater(
            increasing_forecast,
            constant_forecast,
        )

    # Test 5: Missing calendar dates should not be zero-filled.
    def test_missing_calendar_dates_are_not_zero_filled(self):
        records = self.create_records(
            [3] * 14,
            day_gap=2,
        )

        response = forecast_product_demand(
            self.create_request(records)
        )

        result = response.results[0]

        self.assertEqual(result.recorded_days, 14)
        self.assertEqual(result.total_quantity_sold, 42)
        self.assertIsNotNone(result.predicted_total_demand)

    # Test 6: Duplicate branch/product/date records should be rejected.
    def test_duplicate_branch_product_date_is_rejected(self):
        records = self.create_records([5] * 14)

        records.append(records[0].model_copy())

        request = self.create_request(records)

        with self.assertRaisesRegex(
            ValueError,
            "Duplicate demand record found",
        ):
            forecast_product_demand(request)

    # Test 7: Exactly 1.25 ratio should be HIGH.
    def test_high_demand_classification_boundary(self):
        result = classify_demand(
            [6.25, 6.25, 6.25],
            5.0,
        )

        self.assertEqual(result, "HIGH")

    # Test 8: Exactly 0.75 ratio should be MEDIUM.
    def test_medium_demand_classification_boundary(self):
        result = classify_demand(
            [3.75, 3.75, 3.75],
            5.0,
        )

        self.assertEqual(result, "MEDIUM")

    # Test 9: Below 0.75 ratio should be LOW.
    def test_low_demand_classification(self):
        result = classify_demand(
            [3.5, 3.5, 3.5],
            5.0,
        )

        self.assertEqual(result, "LOW")

    # Test 10: Forecast start date should be tomorrow in IST.
    def test_forecast_start_date_is_tomorrow(self):
        timezone = ZoneInfo("Asia/Kolkata")

        before = datetime.now(timezone).date()
        forecast_date = get_next_forecast_date()
        after = datetime.now(timezone).date()

        self.assertIn(
            forecast_date,
            {
                before + timedelta(days=1),
                after + timedelta(days=1),
            },
        )

    # Test 11: Public forecast should use tomorrow,
    # not the latest historical record date.
    def test_public_forecast_uses_tomorrow_not_latest_record_date(self):
        historical_records = self.create_records(
            [5] * 14,
            start_date=date(2026, 12, 1),
        )

        fixed_forecast_start = date(2026, 12, 29)

        request = self.create_request(
            historical_records,
            forecast_days=7,
        )

        with patch(
            "app.product_demand_forecasting.get_next_forecast_date",
            return_value=fixed_forecast_start,
        ):
            actual_response = forecast_product_demand(request)

        expected_result = forecast_product(
            historical_records,
            forecast_days=7,
            history_days=90,
            forecast_start_date=fixed_forecast_start,
        )

        actual_result = actual_response.results[0]

        self.assertEqual(
            actual_result.predicted_daily_demand,
            expected_result.predicted_daily_demand,
        )
        self.assertEqual(
            actual_result.predicted_total_demand,
            expected_result.predicted_total_demand,
        )
        self.assertEqual(actual_result.recorded_days, 14)


if __name__ == "__main__":
    unittest.main()
