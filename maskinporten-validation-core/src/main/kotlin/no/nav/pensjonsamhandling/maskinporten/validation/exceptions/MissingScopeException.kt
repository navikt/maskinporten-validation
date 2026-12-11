package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class MissingScopeException(scope: String): Exception("Missing scope: $scope")
