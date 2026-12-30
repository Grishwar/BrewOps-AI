
import numpy as np
from sklearn.ensemble import IsolationForest

from app.sales_anomaly_schemas import (
    SalesAnomalyRequest,
    SalesAnomalyResponse,
    SalesAnomalyResult,
)


MINIMUM_OBSERVATIONS = 14
CONTAMINATION = 0.05


def detect_sales_anomalies(
    request: SalesAnomalyRequest,
) -> SalesAnomalyResponse:

    records = sorted(
        request.sales_records,
        key=lambda record: record.date
    )

    if len(records) < MINIMUM_OBSERVATIONS:
        return SalesAnomalyResponse(
            model_name="Isolation Forest",
            history_days=request.history_days,
            total_observations=len(records),
            total_anomalies=0,
            data_quality="INSUFFICIENT_DATA",
            results=[],
            message=(
                f"At least {MINIMUM_OBSERVATIONS} daily observations "
                "are required for anomaly detection."
            ),
        )

    dates = [record.date for record in records]

    if len(dates) != len(set(dates)):
        raise ValueError("Duplicate sales dates are not allowed.")

    revenues = np.array(
        [float(record.revenue) for record in records],
        dtype=float
    ).reshape(-1, 1)

    if not np.isfinite(revenues).all():
        raise ValueError("Revenue values must be finite.")

    if np.all(revenues == revenues[0]):
        results = [
            SalesAnomalyResult(
                date=record.date,
                revenue=record.revenue,
                anomaly_score=0.0,
                is_anomaly=False,
                anomaly_type="NORMAL",
            )
            for record in records
        ]

        return SalesAnomalyResponse(
            model_name="Isolation Forest",
            history_days=request.history_days,
            total_observations=len(records),
            total_anomalies=0,
            data_quality="SUFFICIENT",
            results=results,
            message="No revenue variation was detected.",
        )

    model = IsolationForest(
        n_estimators=200,
        contamination=CONTAMINATION,
        random_state=42,
    )

    predictions = model.fit_predict(revenues)
    decision_scores = model.decision_function(revenues)

    median_revenue = float(np.median(revenues))
    results = []

    for record, prediction, decision_score in zip(
        records,
        predictions,
        decision_scores,
    ):
        is_anomaly = int(prediction) == -1

        if is_anomaly:
            anomaly_type = (
                "HIGH_REVENUE"
                if float(record.revenue) > median_revenue
                else "LOW_REVENUE"
            )
        else:
            anomaly_type = "NORMAL"

        results.append(
            SalesAnomalyResult(
                date=record.date,
                revenue=record.revenue,
                anomaly_score=round(
                    float(-decision_score), 6
                ),
                is_anomaly=is_anomaly,
                anomaly_type=anomaly_type,
            )
        )

    total_anomalies = sum(
        result.is_anomaly for result in results
    )

    return SalesAnomalyResponse(
        model_name="Isolation Forest",
        history_days=request.history_days,
        total_observations=len(records),
        total_anomalies=total_anomalies,
        data_quality="SUFFICIENT",
        results=results,
        message=(
            f"Analysed {len(records)} daily revenue observations "
            f"and identified {total_anomalies} anomalies."
        ),
    )
