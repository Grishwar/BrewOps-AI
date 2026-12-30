
import json
from pathlib import Path

import numpy as np
import pandas as pd

from sklearn.ensemble import RandomForestRegressor
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, mean_squared_error


DATA_FILE = (
    Path(__file__).resolve().parent.parent
    / "data"
    / "synthetic_branch_sales.csv"
)

OUTPUT_FILE = (
    Path(__file__).resolve().parent.parent
    / "data"
    / "model_evaluation.json"
)


def create_features(data):
    df = data.copy()
    df["date"] = pd.to_datetime(df["date"])
    df = df.sort_values("date").reset_index(drop=True)

    df["day_index"] = np.arange(len(df))
    df["weekday"] = df["date"].dt.day_of_week
    df["month"] = df["date"].dt.month
    df["is_weekend"] = (df["weekday"] >= 5).astype(int)
    df["lag_1"] = df["revenue"].shift(1)
    df["lag_7"] = df["revenue"].shift(7)
    df["rolling_mean_7"] = (
        df["revenue"].shift(1).rolling(7).mean()
    )

    return df.dropna().reset_index(drop=True)


def evaluate_model(model, X_train, y_train, X_test, y_test):
    model.fit(X_train, y_train)
    predictions = np.maximum(0, model.predict(X_test))

    mae = mean_absolute_error(y_test, predictions)
    rmse = np.sqrt(mean_squared_error(y_test, predictions))

    return {
        "mae": round(float(mae), 2),
        "rmse": round(float(rmse), 2),
    }


def train_models():
    if not DATA_FILE.exists():
        raise FileNotFoundError(f"Dataset not found: {DATA_FILE}")

    data = pd.read_csv(DATA_FILE)

    results = {}

    feature_columns = [
        "day_index",
        "weekday",
        "month",
        "is_weekend",
        "lag_1",
        "lag_7",
        "rolling_mean_7",
    ]

    for branch_id, branch_data in data.groupby("branch_id"):
        branch_name = branch_data["branch_name"].iloc[0]

        df = create_features(branch_data)

        split_index = int(len(df) * 0.8)

        train = df.iloc[:split_index]
        test = df.iloc[split_index:]

        X_train = train[feature_columns]
        y_train = train["revenue"]

        X_test = test[feature_columns]
        y_test = test["revenue"]

        models = {
            "LinearRegression": LinearRegression(),
            "RandomForest": RandomForestRegressor(
                n_estimators=200,
                max_depth=6,
                min_samples_leaf=2,
                random_state=42,
            ),
        }

        model_results = {}

        for model_name, model in models.items():
            model_results[model_name] = evaluate_model(
                model,
                X_train,
                y_train,
                X_test,
                y_test,
            )

        winner = min(
            model_results,
            key=lambda name: model_results[name]["mae"],
        )

        results[str(branch_id)] = {
            "branch_name": branch_name,
            "training_records": len(train),
            "testing_records": len(test),
            "models": model_results,
            "best_model_by_mae": winner,
        }

        print(f"\n{branch_name}")
        print(json.dumps(results[str(branch_id)], indent=2))

    OUTPUT_FILE.write_text(
        json.dumps(results, indent=2),
        encoding="utf-8",
    )

    print(f"\nEvaluation saved to: {OUTPUT_FILE}")


if __name__ == "__main__":
    train_models()
