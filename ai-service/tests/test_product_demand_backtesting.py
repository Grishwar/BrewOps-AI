
import unittest
from datetime import date, timedelta
from statistics import mean

from app.product_demand_forecasting import forecast_product
from app.product_demand_schemas import ProductDemandRecord


class ProductDemandBacktestingTests(unittest.TestCase):

    def create_records(
        self,
        quantities,
        start_date=date(2026, 1, 1),
        day_gaps=None,
    ):
        records = []

        if day_gaps is None:
            day_gaps = [1] * len(quantities)

        if len(day_gaps) != len(quantities):
            raise ValueError(
                "Quantities and day gaps must have equal lengths"
            )

        current_date = start_date

        for index, quantity in enumerate(quantities):
            if index > 0:
                current_date += timedelta(days=day_gaps[index])

            records.append(
                ProductDemandRecord(
                    branch_id=1,
                    branch_name="Backtest Branch",
                    product_id=101,
                    product_name="Backtest Cappuccino",
                    demand_date=current_date,
                    quantity_sold=quantity,
                )
            )

        return records

    def calculate_metrics(self, actual, predicted):
        if len(actual) != len(predicted):
            raise ValueError(
                "Actual and predicted values must have equal lengths"
            )

        if not actual:
            raise ValueError(
                "Evaluation data cannot be empty"
            )

        absolute_errors = [
            abs(actual_value - predicted_value)
            for actual_value, predicted_value in zip(
                actual,
                predicted,
            )
        ]

        mae = mean(absolute_errors)
        actual_total = sum(actual)

        wape = (
            sum(absolute_errors) / actual_total * 100
            if actual_total > 0
            else None
        )

        return {
            "mae": round(mae, 2),
            "wape": round(wape, 2) if wape is not None else None,
            "evaluated_days": len(actual),
        }

    def run_rolling_backtest(
        self,
        records,
        minimum_training_days=14,
        forecast_days=7,
        step_days=7,
    ):
        records = sorted(
            records,
            key=lambda record: record.demand_date,
        )

        if minimum_training_days < 14:
            raise ValueError(
                "Minimum training days cannot be below 14"
            )

        if forecast_days < 1 or step_days < 1:
            raise ValueError(
                "Forecast days and step days must be positive"
            )

        windows = []
        training_end = minimum_training_days

        while training_end < len(records):

            training_records = records[:training_end]

            latest_training_date = max(
                record.demand_date
                for record in training_records
            )

            forecast_start = latest_training_date + timedelta(days=1)

            forecast_dates = [
                forecast_start + timedelta(days=offset)
                for offset in range(forecast_days)
            ]

            forecast = forecast_product(
                records=training_records,
                forecast_days=forecast_days,
                history_days=90,
                forecast_start_date=forecast_start,
            )

            if forecast.predicted_daily_demand is None:
                raise AssertionError(
                    "Eligible training data returned no forecast"
                )

            predictions_by_date = dict(
                zip(
                    forecast_dates,
                    forecast.predicted_daily_demand,
                )
            )

            actual_records = [
                record
                for record in records[training_end:]
                if record.demand_date in predictions_by_date
            ]

            actual = [
                float(record.quantity_sold)
                for record in actual_records
            ]

            predicted = [
                predictions_by_date[record.demand_date]
                for record in actual_records
            ]

            if actual:
                metrics = self.calculate_metrics(
                    actual,
                    predicted,
                )

                windows.append({
                    "training_days": len(training_records),
                    "forecast_start": forecast_start,
                    "forecast_end": (
                        forecast_start
                        + timedelta(days=forecast_days - 1)
                    ),
                    "actual": actual,
                    "predicted": predicted,
                    "evaluated_days": len(actual),
                    "forecast_days": forecast_days,
                    "coverage_percentage": round(
                        len(actual) / forecast_days * 100,
                        2,
                    ),
                    "mae": metrics["mae"],
                    "wape": metrics["wape"],
                })

            training_end += step_days

        return windows

    def test_seven_day_holdout_backtesting(self):
        training_quantities = [5] * 14
        actual_quantities = [5, 6, 5, 4, 5, 6, 5]

        training_records = self.create_records(
            training_quantities
        )

        forecast = forecast_product(
            records=training_records,
            forecast_days=7,
            history_days=90,
        )

        self.assertIsNotNone(forecast.predicted_daily_demand)

        metrics = self.calculate_metrics(
            actual_quantities,
            forecast.predicted_daily_demand,
        )

        print("\nSeven-day holdout backtesting results")
        print("-------------------------------------")
        print("Actual demand:", actual_quantities)
        print("Predicted demand:", forecast.predicted_daily_demand)
        print("MAE:", metrics["mae"])
        print("WAPE:", metrics["wape"], "%")

        self.assertEqual(len(forecast.predicted_daily_demand), 7)
        self.assertGreaterEqual(metrics["mae"], 0)
        self.assertIsNotNone(metrics["wape"])

    def test_rolling_window_backtesting(self):
        quantities = (
            [5] * 14
            + [5, 6, 5, 4, 5, 6, 5]
            + [6, 6, 7, 6, 5, 6, 7]
            + [7, 7, 8, 7, 6, 7, 8]
        )

        records = self.create_records(quantities)

        windows = self.run_rolling_backtest(
            records,
            minimum_training_days=14,
            forecast_days=7,
            step_days=7,
        )

        self.assertEqual(len(windows), 3)

        print("\nRolling-window backtesting results")
        print("----------------------------------")

        for index, window in enumerate(windows, start=1):
            print(f"\nWindow {index}")
            print("Training days:", window["training_days"])
            print(
                "Forecast period:",
                window["forecast_start"],
                "to",
                window["forecast_end"],
            )
            print("Evaluated days:", window["evaluated_days"])
            print("Coverage:", window["coverage_percentage"], "%")
            print("Actual:", window["actual"])
            print("Predicted:", window["predicted"])
            print("MAE:", window["mae"])
            print("WAPE:", window["wape"], "%")

        self.assertTrue(
            all(window["mae"] >= 0 for window in windows)
        )

    def test_missing_actual_dates_are_excluded(self):
        training_records = self.create_records(
            [5] * 14,
            start_date=date(2026, 1, 1),
        )

        actual_records = self.create_records(
            [6, 4, 5],
            start_date=date(2026, 1, 16),
            day_gaps=[1, 2, 3],
        )

        records = training_records + actual_records

        windows = self.run_rolling_backtest(
            records,
            minimum_training_days=14,
            forecast_days=7,
            step_days=7,
        )

        self.assertGreaterEqual(len(windows), 1)

        first_window = windows[0]

        self.assertEqual(first_window["evaluated_days"], 3)
        self.assertEqual(first_window["forecast_days"], 7)

        self.assertAlmostEqual(
            first_window["coverage_percentage"],
            42.86,
            places=2,
        )

    def test_perfect_forecast_has_zero_error(self):
        actual = [5, 5, 5, 5, 5, 5, 5]
        predicted = [5, 5, 5, 5, 5, 5, 5]

        metrics = self.calculate_metrics(actual, predicted)

        self.assertEqual(metrics["mae"], 0.0)
        self.assertEqual(metrics["wape"], 0.0)

    def test_forecast_with_higher_error(self):
        actual = [5, 5, 5, 5, 5, 5, 5]
        predicted = [8, 8, 8, 8, 8, 8, 8]

        metrics = self.calculate_metrics(actual, predicted)

        self.assertEqual(metrics["mae"], 3.0)
        self.assertEqual(metrics["wape"], 60.0)

    def test_wape_handles_zero_actual_total(self):
        actual = [0, 0, 0]
        predicted = [1, 2, 3]

        metrics = self.calculate_metrics(actual, predicted)

        self.assertIsNone(metrics["wape"])

    def test_metrics_reject_different_array_lengths(self):
        with self.assertRaises(ValueError):
            self.calculate_metrics(
                [5, 6, 7],
                [5, 6],
            )

    def test_metrics_reject_empty_evaluation_data(self):
        with self.assertRaises(ValueError):
            self.calculate_metrics([], [])


if __name__ == "__main__":
    unittest.main()
