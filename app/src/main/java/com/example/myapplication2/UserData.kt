package com.example.myapplication2

data class User(
    val fullName: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val idNumber: String? = null,
    val section: String? = null,
    val password: String? = null,
    val role: String? = null,

)
data class Admin(
    val fullName: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val password: String? = null,
    val userType: String? = "admin"
)


