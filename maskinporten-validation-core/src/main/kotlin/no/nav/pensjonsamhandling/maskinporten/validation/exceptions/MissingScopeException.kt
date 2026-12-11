package no.nav.pensjonsamhandling.maskinporten.validation.exceptions

class MissingScopeException(scope: String, actualScope: String): Exception("Missing scope: $scope. Scope in token: $actualScope")
