package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class MissingConsentException(consent: String): Exception("Missing consent: $consent")
