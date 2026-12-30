
from datetime import date, timedelta

import numpy as np
from sklearn.metrics import mean_absolute_error, mean_squared_error


MIN_RECORDED_DAYS_FOR_EVALUATION = 7
MIN_RECORDED_DAYS_FOR_WEEKDAY_PATTERN = 14


def _predict_next_day(sales, observed, target_date, start_date):
    """
    Forecast using recorded positive sales only.
    Missing/zero-filled dates are not treated as confirmed zero demand.
    """

    recorded_sales = sales[observed]

    if len(recorded_sales) == 0:
        return 0.0

    overall_average = float(np.mean(recorded_sales))

    recent_indices = np.where(observed)[0][-14:]
    recent_average = float(np.mean(sales[recent_indices]))

    weekday_values = []

    for index in np.where(observed)[0]:
        historical_date = start_date + timedelta(days=int(index))

        if historical_date.weekday() == target_date.weekday():
            weekday_values.append(float(sales[index]))

    if len(weekday_values) >= 2:
        weekday_average = float(np.mean(weekday_values))
    else:
        weekday_average = overall_average

    prediction = (
        0.50 * weekday_average
        + 0.30 * recent_average
        + 0.20 * overall_average
    )

    return max(0.0, prediction)


def predict_sales(
    historical_sales: list[float],
    forecast_days: int = 7,
    start_date: date | None = None,
):
    if len(historical_sales) < 21:
        raise ValueError("At least 21 calendar days are required.")

    if any(
        not np.isfinite(sale) or sale < 0
        for sale in historical_sales
    ):
        raise ValueError("Sales values must be finite and non-negative.")

    if forecast_days < 1 or forecast_days > 30:
        raise ValueError("Forecast days must be between 1 and 30.")

    if start_date is None:
        start_date = date.today() - timedelta(
            days=len(historical_sales) - 1
        )

    sales = np.asarray(historical_sales, dtype=float)

    # Positive values are recorded completed-order revenue.
    # Zero values are treated as unrecorded/unknown.
    observed = sales > 0

    recorded_days = int(np.sum(observed))
    unrecorded_days = len(sales) - recorded_days

    if recorded_days == 0:
        raise ValueError("No recorded positive sales are available.")

    predictions = []
    evaluation = None

    # Evaluate only when enough recorded observations exist.
    if recorded_days >= MIN_RECORDED_DAYS_FOR_EVALUATION:
        split_index = len(sales) - 7
        validation_predictions = []
        validation_actuals = []

        for index in range(split_index, len(sales)):
            if not observed[index]:
                continue

            prediction = _predict_next_day(
                sales[:index],
                observed[:index],
                start_date + timedelta(days=index),
                start_date,
            )

            validation_predictions.append(prediction)
            validation_actuals.append(sales[index])

        if validation_actuals:
            mae = mean_absolute_error(
                validation_actuals,
                validation_predictions,
            )

            rmse = np.sqrt(
                mean_squared_error(
                    validation_actuals,
                    validation_predictions,
                )
            )

            evaluation = {
                "validation_recorded_days": len(validation_actuals),
                "mae": round(float(mae), 2),
                "rmse": round(float(rmse), 2),
            }

    # Generate future predictions.
    for index in range(len(sales), len(sales) + forecast_days):
        target_date = start_date + timedelta(days=index)

        prediction = _predict_next_day(
            sales,
            observed,
            target_date,
            start_date,
        )

        predictions.append(round(prediction, 2))

    if recorded_days < MIN_RECORDED_DAYS_FOR_WEEKDAY_PATTERN:
        data_quality = "LIMITED"
        forecast_note = (
            "Limited recorded sales history. "
            "Forecast is an experimental baseline."
        )
    else:
        data_quality = "MODERATE"
        forecast_note = (
            "Forecast uses recorded sales observations. "
            "Unrecorded dates are not assumed to have zero demand."
        )

    return {
        "historical_days": len(sales),
        "recorded_sales_days": recorded_days,
        "unrecorded_days": unrecorded_days,
        "forecast_days": forecast_days,
        "predicted_sales": predictions,
        "predicted_total": round(sum(predictions), 2),
        "model": "Recorded-Sales Smoothed Weekday Baseline",
        "data_source": "REAL_POSTGRESQL_SALES",
        "data_quality": data_quality,
        "forecast_note": forecast_note,
        "evaluation": evaluation,
    }
