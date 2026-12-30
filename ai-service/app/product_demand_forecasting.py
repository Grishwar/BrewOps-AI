
from collections import defaultdict
from datetime import date, datetime, timedelta
from statistics import mean
from zoneinfo import ZoneInfo

from app.product_demand_schemas import (
    ProductDemandForecastRequest,
    ProductDemandForecastResponse,
    ProductDemandForecastResult,
)


MODEL_NAME = "Recorded Product Demand Weekday Baseline"

MINIMUM_RECORDED_DAYS = 14

BUSINESS_TIMEZONE = ZoneInfo("Asia/Kolkata")


def get_next_forecast_date() -> date:
    """Return tomorrow's date in the business timezone."""
    today = datetime.now(BUSINESS_TIMEZONE).date()
    return today + timedelta(days=1)


def classify_demand(
    predicted_daily_demand: list[float],
    historical_average: float,
) -> str:

    if not predicted_daily_demand or historical_average <= 0:
        return "INSUFFICIENT_DATA"

    forecast_average = mean(predicted_daily_demand)

    ratio = forecast_average / historical_average

    if ratio >= 1.25:
        return "HIGH"

    if ratio >= 0.75:
        return "MEDIUM"

    return "LOW"


def forecast_product(
    records: list,
    forecast_days: int,
    history_days: int,
    forecast_start_date: date | None = None,
) -> ProductDemandForecastResult:

    if not records:
        raise ValueError(
            "At least one demand record is required"
        )

    first = records[0]

    quantities_by_date = {
        record.demand_date: float(record.quantity_sold)
        for record in records
    }

    recorded_dates = sorted(quantities_by_date)

    quantities = [
        quantities_by_date[record_date]
        for record_date in recorded_dates
    ]

    total_quantity = sum(quantities)
    recorded_days = len(quantities)

    historical_average = mean(quantities)

    base_result = {
        "branch_id": first.branch_id,
        "branch_name": first.branch_name,
        "product_id": first.product_id,
        "product_name": first.product_name,
        "recorded_days": recorded_days,
        "total_quantity_sold": int(total_quantity),
        "average_quantity_per_recorded_day": historical_average,
        "forecast_days": forecast_days,
    }

    if recorded_days < MINIMUM_RECORDED_DAYS:

        return ProductDemandForecastResult(
            **base_result,
            predicted_daily_demand=None,
            predicted_total_demand=None,
            demand_level="INSUFFICIENT_DATA",
            data_quality="INSUFFICIENT_DATA",
        )

    weekday_values = defaultdict(list)

    for record_date, quantity in quantities_by_date.items():
        weekday_values[record_date.weekday()].append(quantity)

    recent_values = quantities[-7:]
    recent_average = mean(recent_values)

    if forecast_start_date is None:
        forecast_start_date = (
            max(recorded_dates) + timedelta(days=1)
        )

    predictions = []

    for offset in range(forecast_days):

        forecast_date = (
            forecast_start_date + timedelta(days=offset)
        )

        weekday_history = weekday_values.get(
            forecast_date.weekday(),
            [],
        )

        weekday_average = (
            mean(weekday_history)
            if weekday_history
            else historical_average
        )

        predicted_quantity = (
            0.50 * weekday_average
            + 0.30 * recent_average
            + 0.20 * historical_average
        )

        predictions.append(
            round(max(0.0, predicted_quantity), 2)
        )

    predicted_total = round(sum(predictions), 2)

    return ProductDemandForecastResult(
        **base_result,
        predicted_daily_demand=predictions,
        predicted_total_demand=predicted_total,
        demand_level=classify_demand(
            predictions,
            historical_average,
        ),
        data_quality="SUFFICIENT",
    )


def forecast_product_demand(
    request: ProductDemandForecastRequest,
) -> ProductDemandForecastResponse:

    grouped_records = defaultdict(list)
    seen_records = set()

    # Production forecasts always start tomorrow.
    forecast_start_date = get_next_forecast_date()

    for record in request.demand_records:

        key = (
            record.branch_id,
            record.product_id,
            record.demand_date,
        )

        if key in seen_records:
            raise ValueError(
                "Duplicate demand record found for "
                f"branch {record.branch_id}, "
                f"product {record.product_id}, "
                f"date {record.demand_date}"
            )

        seen_records.add(key)

        grouped_records[
            (record.branch_id, record.product_id)
        ].append(record)

    results = []

    for records in grouped_records.values():

        records.sort(
            key=lambda item: item.demand_date
        )

        result = forecast_product(
            records,
            request.forecast_days,
            request.history_days,
            forecast_start_date=forecast_start_date,
        )

        results.append(result)

    results.sort(
        key=lambda item: (
            item.branch_id,
            item.product_name,
        )
    )

    forecasted_count = sum(
        item.predicted_total_demand is not None
        for item in results
    )

    insufficient_count = len(results) - forecasted_count

    return ProductDemandForecastResponse(
        model_name=MODEL_NAME,
        history_days=request.history_days,
        forecast_days=request.forecast_days,
        total_products=len(results),
        forecasted_products=forecasted_count,
        insufficient_data_products=insufficient_count,
        results=results,
        message=(
            "Product demand forecasting completed."
            if forecasted_count
            else "Insufficient recorded sales history "
                 "to forecast product demand."
        ),
    )
