
from datetime import date, timedelta
from functools import lru_cache
from pathlib import Path

import joblib
import numpy as np
import pandas as pd


BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_DIR = BASE_DIR / "models"

EXPECTED_FEATURES = [
    "day_index",
    "weekday",
    "month",
    "is_weekend",
    "lag_1",
    "lag_7",
    "rolling_mean_7",
]


@lru_cache(maxsize=2)
def load_branch_model(branch_id: int):
    """Load and cache the trained model for a branch."""

    if branch_id not in (1, 2):
        raise ValueError(f"Unsupported branch ID: {branch_id}")

    model_file = MODEL_DIR / f"branch_{branch_id}_sales.joblib"

    if not model_file.exists():
        raise FileNotFoundError(
            f"Trained model not found for branch {branch_id}: {model_file}"
        )

    artifact = joblib.load(model_file)

    if artifact.get("branch_id") != branch_id:
        raise ValueError("Model branch ID does not match the requested branch.")

    if artifact.get("feature_columns") != EXPECTED_FEATURES:
        raise ValueError("Saved model feature columns do not match prediction features.")

    return artifact


def forecast_branch_sales(
    branch_id: int,
    historical_sales: list[float],
    forecast_days: int = 7,
    start_date: date | None = None,
):
    """Generate a branch-specific sales forecast using its saved model."""

    if len(historical_sales) < 7:
        raise ValueError("At least 7 days of historical sales are required.")

    if not all(
        np.isfinite(sale) and sale >= 0
        for sale in historical_sales
    ):
        raise ValueError("Historical sales must contain finite, non-negative values.")

    if not 1 <= forecast_days <= 30:
        raise ValueError("Forecast days must be between 1 and 30.")

    artifact = load_branch_model(branch_id)
    model = artifact["model"]

    if start_date is None:
        start_date = date.today() - timedelta(
            days=len(historical_sales) - 1
        )

    sales = [float(value) for value in historical_sales]
    predictions = []

    for step in range(forecast_days):
        next_date = start_date + timedelta(days=len(sales))

        features = {
            "day_index": len(sales),
            "weekday": next_date.weekday(),
            "month": next_date.month,
            "is_weekend": int(next_date.weekday() >= 5),
            "lag_1": sales[-1],
            "lag_7": sales[-7],
            "rolling_mean_7": float(np.mean(sales[-7:])),
        }

        input_data = pd.DataFrame(
            [features],
            columns=EXPECTED_FEATURES,
        )

        predicted_sales = float(model.predict(input_data)[0])
        predicted_sales = round(max(0.0, predicted_sales), 2)

        predictions.append({
            "date": next_date.isoformat(),
            "predicted_sales": predicted_sales,
        })

        # Include the prediction when calculating the next forecast day.
        sales.append(predicted_sales)

    return {
        "branch_id": artifact["branch_id"],
        "branch_name": artifact["branch_name"],
        "model": artifact["model_name"],
        "data_source": artifact["data_source"],
        "historical_days": len(historical_sales),
        "forecast_days": forecast_days,
        "predictions": predictions,
        "predicted_total": round(
            sum(item["predicted_sales"] for item in predictions), 2
        ),
    }
