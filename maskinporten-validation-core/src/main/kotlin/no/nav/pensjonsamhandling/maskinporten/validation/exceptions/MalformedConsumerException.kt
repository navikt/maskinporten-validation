package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class MalformedConsumerException(consumer: String): Exception("Malformed consumer claim: $consumer")
