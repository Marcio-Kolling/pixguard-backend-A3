package com.pixguard.android.data

object AccountValidation {
    fun profile(name: String, email: String) {
        require(name.trim().length in 1..120) { "Informe um nome de até 120 caracteres." }
        require(email.trim().length in 3..254 && email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Informe um e-mail válido."
        }
    }
    fun registration(name: String, email: String, password: String, confirmation: String) {
        profile(name, email)
        require(password.length >= 12) { "A senha deve ter pelo menos 12 caracteres." }
        require(password.toByteArray(Charsets.UTF_8).size <= 72) { "A senha deve ocupar no máximo 72 bytes; use menos caracteres." }
        require(password == confirmation) { "As senhas não coincidem." }
    }
}
