
import unittest
from datetime import date, timedelta
from decimal import Decimal

from app.sales_anomaly_detection import detect_sales_anomalies
from app.sales_anomaly_schemas import (
    DailySalesRecord,
    SalesAnomalyRequest,
)


class SalesAnomalyDetectionTests(unittest.TestCase):

    def create_records(
        self,
        revenues,
        start_date=date(2026, 1, 1),
        day_gap=1,
    ):
        records = []

        for index, revenue in enumerate(revenues):
            records.append(
                DailySalesRecord(
                    date=start_date + timedelta(days=index * day_gap),
                    revenue=Decimal(str(revenue)),
                )
            )

        return records

    def create_request(self, records, history_days=90):
        return SalesAnomalyRequest(
            history_days=history_days,
            sales_records=records,
        )

    # Test 1: Fewer than 14 observations should be insufficient.
    def test_fewer_than_14_observations_is_insufficient(self):
        records = self.create_records([100] * 13)

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        self.assertEqual(response.total_observations, 13)
        self.assertEqual(response.total_anomalies, 0)
        self.assertEqual(response.data_quality, "INSUFFICIENT_DATA")
        self.assertEqual(response.results, [])

    # Test 2: Exactly 14 observations should be accepted.
    def test_exactly_14_observations_is_sufficient(self):
        records = self.create_records([100] * 14)

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        self.assertEqual(response.total_observations, 14)
        self.assertEqual(response.data_quality, "SUFFICIENT")
        self.assertEqual(len(response.results), 14)

    # Test 3: Constant revenue should produce no anomalies.
    def test_constant_revenue_produces_no_anomalies(self):
        records = self.create_records([500] * 20)

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        self.assertEqual(response.total_anomalies, 0)
        self.assertTrue(
            all(not result.is_anomaly for result in response.results)
        )
        self.assertTrue(
            all(
                result.anomaly_type == "NORMAL"
                for result in response.results
            )
        )

    # Test 4: Results should be chronologically sorted.
    def test_results_are_chronologically_sorted(self):
        records = self.create_records(
            [100, 110, 105, 120, 115, 108, 112,
             118, 125, 107, 111, 116, 109, 114]
        )

        records.reverse()

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        result_dates = [
            result.date for result in response.results
        ]

        self.assertEqual(result_dates, sorted(result_dates))

    # Test 5: Duplicate sales dates should be rejected.
    def test_duplicate_sales_dates_are_rejected(self):
        records = self.create_records([100] * 14)
        records.append(records[0].model_copy())

        with self.assertRaisesRegex(
            ValueError,
            "Duplicate sales dates are not allowed",
        ):
            detect_sales_anomalies(
                self.create_request(records)
            )

    # Test 6: An extreme high-revenue observation should be detected.
    def test_extreme_revenue_is_detected(self):
        revenues = [100] * 19 + [10000]
        records = self.create_records(revenues)

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        extreme_result = response.results[-1]

        self.assertTrue(extreme_result.is_anomaly)
        self.assertEqual(
            extreme_result.anomaly_type,
            "HIGH_REVENUE",
        )
        self.assertGreater(extreme_result.anomaly_score, 0)

    # Test 7: Negative revenue should be rejected by schema.
    def test_negative_revenue_is_rejected(self):
        with self.assertRaises(ValueError):
            DailySalesRecord(
                date=date(2026, 1, 1),
                revenue=Decimal("-100"),
            )

    # Test 8: Empty history should return insufficient data.
    def test_empty_history_is_insufficient(self):
        response = detect_sales_anomalies(
            self.create_request([])
        )

        self.assertEqual(response.total_observations, 0)
        self.assertEqual(response.total_anomalies, 0)
        self.assertEqual(response.data_quality, "INSUFFICIENT_DATA")
        self.assertEqual(response.results, [])

    # Test 9: Missing calendar dates should not be zero-filled.
    def test_missing_calendar_dates_are_not_zero_filled(self):
        records = self.create_records(
            [100] * 14,
            day_gap=2,
        )

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        self.assertEqual(response.total_observations, 14)
        self.assertEqual(len(response.results), 14)

        self.assertEqual(
            response.results[0].date,
            date(2026, 1, 1),
        )
        self.assertEqual(
            response.results[-1].date,
            date(2026, 1, 27),
        )

    # Test 10: An extreme revenue drop should be detected.
    def test_extreme_low_revenue_is_detected(self):
        revenues = [1000] * 19 + [10]
        records = self.create_records(revenues)

        response = detect_sales_anomalies(
            self.create_request(records)
        )

        extreme_result = response.results[-1]

        self.assertTrue(extreme_result.is_anomaly)
        self.assertEqual(
            extreme_result.anomaly_type,
            "LOW_REVENUE",
        )
        self.assertGreater(extreme_result.anomaly_score, 0)


if __name__ == "__main__":
    unittest.main()
