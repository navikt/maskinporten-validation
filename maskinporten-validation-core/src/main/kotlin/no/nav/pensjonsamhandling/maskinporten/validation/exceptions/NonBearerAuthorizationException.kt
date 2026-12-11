package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class NonBearerAuthorizationException(type: String): Exception("Authorization header is not of type Bearer: $type")
