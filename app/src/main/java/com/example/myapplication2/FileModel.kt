package com.example.myapplication2

data class FilesModel(
    val id: String = "",
    val title: String = "",
    val link: String = "",
    val type: String = "link", // Added this field to fix the error
    val timestamp: Long = 0
)