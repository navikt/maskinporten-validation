package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class MissingAuthorizationHeaderException(headers: Collection<String>): Exception("Missing authorization header. Found headers: $headers")
