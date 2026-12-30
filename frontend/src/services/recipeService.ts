
import axios from 'axios'

import type {
  Recipe,
  RecipeRequest,
  Product,
  Ingredient,
} from '../types/recipe'

const API_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081'

const getConfig = () => {
  const token = localStorage.getItem('brewops_token')

  return {
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
  }
}

const recipeService = {
  async getAllRecipes(): Promise<Recipe[]> {
    const response = await axios.get<Recipe[]>(
      `${API_URL}/api/recipes`,
      getConfig()
    )
    return response.data
  },

  async getProducts(): Promise<Product[]> {
    const response = await axios.get<Product[]>(
      `${API_URL}/api/products`,
      getConfig()
    )
    return response.data
  },

  async getIngredients(): Promise<Ingredient[]> {
    const response = await axios.get<Ingredient[]>(
      `${API_URL}/api/ingredients`,
      getConfig()
    )
    return response.data
  },

  async createRecipe(request: RecipeRequest): Promise<Recipe> {
    const response = await axios.post<Recipe>(
      `${API_URL}/api/recipes`,
      request,
      getConfig()
    )
    return response.data
  },

  async updateRecipe(
    id: number,
    request: RecipeRequest
  ): Promise<Recipe> {
    const response = await axios.put<Recipe>(
      `${API_URL}/api/recipes/${id}`,
      request,
      getConfig()
    )
    return response.data
  },

  async deleteRecipe(id: number): Promise<string> {
    const response = await axios.delete<string>(
      `${API_URL}/api/recipes/${id}`,
      getConfig()
    )
    return response.data
  },
}

export default recipeService
