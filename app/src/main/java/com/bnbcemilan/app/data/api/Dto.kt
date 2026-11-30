package com.bnbcemilan.app.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * DTO longgar untuk GET /api/products. Angka/boolean memakai JsonElement supaya
 * "16000" (string) maupun 16000 (angka) sama-sama diterima; konversi ada di Mappers.kt.
 */
@Serializable
data class ProductsResponse(
    val products: List<ProductDto>? = null,
    val categories: List<CategoryDto>? = null,
    val bestSellerReady: JsonElement? = null,
    val bestSellerFill: JsonElement? = null,
)

@Serializable
data class ProductDto(
    val id: JsonElement? = null,
    val name: String? = null,
    val category: JsonElement? = null,
    val desc: String? = null,
    val price: JsonElement? = null,
    val cartName: String? = null,
    val sku: String? = null,
    val isSold: JsonElement? = null,
    val sold: JsonElement? = null,
    val rating: RatingDto? = null,
    val bestSeller: JsonElement? = null,
    val variantGroups: List<VariantGroupDto>? = null,
)

@Serializable
data class RatingDto(
    val avg: JsonElement? = null,
    val count: JsonElement? = null,
)

@Serializable
data class VariantGroupDto(
    val title: String? = null,
    val hint: String? = null,
    val asName: JsonElement? = null,
    val options: List<VariantOptionDto>? = null,
)

@Serializable
data class VariantOptionDto(
    val id: JsonElement? = null,
    val label: String? = null,
    val price: JsonElement? = null,
    val extra: JsonElement? = null,
    val icon: String? = null,
)

@Serializable
data class CategoryDto(
    val id: JsonElement? = null,
    val name: String? = null,
    val emoji: String? = null,
    val color: String? = null,
    @SerialName("sort_order") val sortOrder: JsonElement? = null,
)
