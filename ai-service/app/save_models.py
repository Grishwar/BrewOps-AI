
import json
from pathlib import Path

import joblib
import pandas as pd

from sklearn.ensemble import RandomForestRegressor
from sklearn.linear_model import LinearRegression

from app.train_model import create_features


BASE_DIR = Path(__file__).resolve().parent.parent
DATA_FILE = BASE_DIR / "data" / "synthetic_branch_sales.csv"
EVALUATION_FILE = BASE_DIR / "data" / "model_evaluation.json"
MODEL_DIR = BASE_DIR / "models"

FEATURE_COLUMNS = [
    "day_index",
    "weekday",
    "month",
    "is_weekend",
    "lag_1",
    "lag_7",
    "rolling_mean_7",
]


def save_best_models():
    data = pd.read_csv(DATA_FILE)
    evaluations = json.loads(EVALUATION_FILE.read_text(encoding="utf-8"))

    MODEL_DIR.mkdir(parents=True, exist_ok=True)

    for branch_id, branch_data in data.groupby("branch_id"):
        branch_key = str(branch_id)
        evaluation = evaluations[branch_key]

        best_model_name = evaluation["best_model_by_mae"]

        if best_model_name == "LinearRegression":
            model = LinearRegression()
        elif best_model_name == "RandomForest":
            model = RandomForestRegressor(
                n_estimators=200,
                max_depth=6,
                min_samples_leaf=2,
                random_state=42,
            )
        else:
            raise ValueError(f"Unknown model: {best_model_name}")

        features = create_features(branch_data)

        model.fit(
            features[FEATURE_COLUMNS],
            features["revenue"],
        )

        model_file = MODEL_DIR / f"branch_{branch_id}_sales.joblib"

        joblib.dump({
            "model": model,
            "branch_id": int(branch_id),
            "branch_name": evaluation["branch_name"],
            "model_name": best_model_name,
            "feature_columns": FEATURE_COLUMNS,
            "data_source": "SYNTHETIC",
        }, model_file)

        print(
            f"Saved {best_model_name} for "
            f"{evaluation['branch_name']}: {model_file}"
        )


if __name__ == "__main__":
    save_best_models()
