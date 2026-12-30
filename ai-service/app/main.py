
from datetime import date

from fastapi import FastAPI, HTTPException, Query

from app.forecast import predict_sales
from app.branch_forecast import forecast_branch_sales

from app.inventory_schemas import (
    InventoryOptimizationRequest,
    InventoryOptimizationResponse,
)

from app.inventory_optimization import optimize_inventory

from app.sales_anomaly_schemas import (
    SalesAnomalyRequest,
    SalesAnomalyResponse,
)

from app.sales_anomaly_detection import detect_sales_anomalies

from app.product_demand_schemas import (
    ProductDemandForecastRequest,
    ProductDemandForecastResponse,
)

from app.product_demand_forecasting import forecast_product_demand


app = FastAPI(
    title="BrewOps AI Service",
    description="AI-powered coffeehouse operations and intelligence service",
    version="1.0.0"
)


@app.get("/")
def root():
    return {
        "message": "Welcome to BrewOps AI Service",
        "status": "running"
    }


@app.get("/health")
def health_check():
    return {
        "service": "BrewOps AI",
        "status": "healthy"
    }


# --------------------------------------------------
# SALES FORECASTING
# --------------------------------------------------

@app.get("/forecast/sales")
def sales_forecast(
    historical_sales: list[float] = Query(...),
    forecast_days: int = Query(default=7, ge=1, le=30)
):
    try:
        return predict_sales(historical_sales, forecast_days)
    except ValueError as error:
        raise HTTPException(status_code=400, detail=str(error))


@app.get("/forecast/branch/{branch_id}")
def branch_sales_forecast(
    branch_id: int,
    historical_sales: list[float] = Query(...),
    forecast_days: int = Query(default=7, ge=1, le=30),
    start_date: date | None = Query(default=None)
):
    try:
        return forecast_branch_sales(
            branch_id=branch_id,
            historical_sales=historical_sales,
            forecast_days=forecast_days,
            start_date=start_date
        )
    except ValueError as error:
        raise HTTPException(status_code=400, detail=str(error))
    except FileNotFoundError as error:
        raise HTTPException(status_code=503, detail=str(error))


# --------------------------------------------------
# AI INVENTORY OPTIMIZATION
# --------------------------------------------------

@app.post(
    "/inventory/optimize",
    response_model=InventoryOptimizationResponse
)
def inventory_optimization(
    request: InventoryOptimizationRequest
):
    try:
        return optimize_inventory(request)

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )


# --------------------------------------------------
# AI SALES ANOMALY DETECTION
# --------------------------------------------------

@app.post(
    "/sales/anomalies",
    response_model=SalesAnomalyResponse
)
def sales_anomaly_detection(
    request: SalesAnomalyRequest
):
    try:
        return detect_sales_anomalies(request)

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )


# --------------------------------------------------
# AI PRODUCT DEMAND FORECASTING
# --------------------------------------------------

@app.post(
    "/product-demand/forecast",
    response_model=ProductDemandForecastResponse
)
def product_demand_forecasting(
    request: ProductDemandForecastRequest
):
    try:
        return forecast_product_demand(request)

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )
