
export interface RecipeIngredient {
  ingredientId: number
  ingredientName: string
  unit: string
  quantity: number
}

export interface Recipe {
  id: number
  productId: number
  productName: string
  instructions: string
  ingredients: RecipeIngredient[]
  createdAt: string
  updatedAt: string
}

export interface Product {
  id: number
  productName: string
  productCode: string
  description: string
  category: string
  price: number
  imageUrl: string
  available: boolean
}

export interface Ingredient {
  id: number
  ingredientName: string
  ingredientCode: string
  unit: string
  description: string
  active: boolean
}

export interface RecipeIngredientRequest {
  ingredientId: number
  quantity: number
}

export interface RecipeRequest {
  productId: number
  instructions: string
  ingredients: RecipeIngredientRequest[]
}
