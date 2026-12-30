
from collections import defaultdict
from decimal import Decimal, ROUND_HALF_UP

from app.inventory_schemas import (
    InventoryOptimizationRequest,
    InventoryOptimizationResponse,
    IngredientOptimizationResult,
)


ZERO = Decimal("0")
THREE_DECIMAL_PLACES = Decimal("0.001")


def _round_quantity(value: Decimal) -> Decimal:
    return value.quantize(
        THREE_DECIMAL_PLACES,
        rounding=ROUND_HALF_UP
    )


def optimize_inventory(
    request: InventoryOptimizationRequest
) -> InventoryOptimizationResponse:
    """
    Generate branch-wise ingredient inventory recommendations.

    Calendar-day forecasts are produced only when the caller confirms
    complete daily history coverage. Otherwise, the service reports
    recorded-day averages but does not invent stockout dates or reorder
    quantities from incomplete history.
    """

    # Aggregate consumption by branch, ingredient and date.
    daily_totals = defaultdict(Decimal)

    for record in request.consumption_records:
        key = (
            record.branch_id,
            record.ingredient_id,
            record.consumption_date
        )
        daily_totals[key] += record.quantity

    # Aggregate totals and count distinct recorded consumption days.
    ingredient_totals = defaultdict(Decimal)
    ingredient_dates = defaultdict(set)

    for (branch_id, ingredient_id, consumption_date), quantity in (
        daily_totals.items()
    ):
        key = (branch_id, ingredient_id)

        ingredient_totals[key] += quantity
        ingredient_dates[key].add(consumption_date)

    results = []

    for item in request.inventory_items:
        key = (item.branch_id, item.ingredient_id)

        recorded_consumption = ingredient_totals.get(key, ZERO)
        consumption_days = len(ingredient_dates.get(key, set()))

        if consumption_days > 0:
            average_recorded_day = (
                recorded_consumption / Decimal(consumption_days)
            )
        else:
            average_recorded_day = ZERO

        predicted_consumption = None
        estimated_days_until_stockout = None
        recommended_reorder_quantity = None

        if recorded_consumption == ZERO:
            data_quality = "NO_HISTORY"

        elif request.daily_coverage_complete:
            data_quality = "SUFFICIENT"

            average_calendar_day = (
                recorded_consumption / Decimal(request.history_days)
            )

            predicted_consumption = _round_quantity(
                average_calendar_day * Decimal(request.forecast_days)
            )

            if average_calendar_day > ZERO:
                estimated_days_until_stockout = float(
                    item.available_quantity / average_calendar_day
                )

            # Suggested quantity covers forecast demand plus the
            # existing minimum stock buffer.
            recommended_reorder_quantity = max(
                ZERO,
                predicted_consumption
                + item.minimum_stock_level
                - item.available_quantity
            )

            recommended_reorder_quantity = _round_quantity(
                recommended_reorder_quantity
            )

        else:
            data_quality = "INCOMPLETE_COVERAGE"

        if item.available_quantity <= ZERO:
            stock_status = "OUT_OF_STOCK"

        elif item.available_quantity <= item.minimum_stock_level:
            stock_status = "LOW_STOCK"

        elif not request.daily_coverage_complete:
            stock_status = "INSUFFICIENT_DATA"

        else:
            stock_status = "HEALTHY"

        results.append(
            IngredientOptimizationResult(
                branch_id=item.branch_id,
                branch_name=item.branch_name,
                ingredient_id=item.ingredient_id,
                ingredient_name=item.ingredient_name,
                unit=item.unit,
                available_quantity=item.available_quantity,
                minimum_stock_level=item.minimum_stock_level,
                recorded_consumption=_round_quantity(
                    recorded_consumption
                ),
                consumption_days=consumption_days,
                average_consumption_per_recorded_day=_round_quantity(
                    average_recorded_day
                ),
                forecast_days=request.forecast_days,
                predicted_consumption=predicted_consumption,
                estimated_days_until_stockout=(
                    round(estimated_days_until_stockout, 2)
                    if estimated_days_until_stockout is not None
                    else None
                ),
                stock_status=stock_status,
                recommended_reorder_quantity=(
                    recommended_reorder_quantity
                ),
                data_quality=data_quality
            )
        )

    return InventoryOptimizationResponse(
        model_name="Recorded Consumption Baseline",
        history_days=request.history_days,
        forecast_days=request.forecast_days,
        daily_coverage_complete=request.daily_coverage_complete,
        total_inventory_items=len(results),
        results=results,
        message=(
            "Forecasts use calendar-day averages because complete daily "
            "history coverage was confirmed."
            if request.daily_coverage_complete
            else
            "Historical records are incomplete or coverage is unconfirmed. "
            "Recorded-day averages are informational only; demand forecasts, "
            "stockout estimates and reorder quantities are withheld."
        )
    )
