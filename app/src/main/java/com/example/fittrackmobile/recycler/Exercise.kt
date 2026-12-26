package com.example.fittrackmobile.recycler

data class Exercise(
    val id: Int,
    val name: String,
    val muscle: String,
    val type: String,
    val unit: String,
    val favorite: Boolean = false,
    val added: Boolean = false
)
