package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.annotation.Maskinporten
import org.springframework.web.method.HandlerMethod


internal val HandlerMethod.maskinportenAnnotation: Maskinporten?
    get() = getMethodAnnotation(Maskinporten::class.java)
        ?: beanType.maskinportenAnnotation

private val Class<*>.maskinportenAnnotation: Maskinporten?
    get() = getAnnotation(Maskinporten::class.java)
        ?: superclass?.maskinportenAnnotation
