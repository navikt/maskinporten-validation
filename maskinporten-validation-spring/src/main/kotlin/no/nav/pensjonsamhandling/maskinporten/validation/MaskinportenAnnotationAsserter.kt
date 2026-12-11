package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorHandlerInterceptor
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorInterceptorConfigurer
import org.springframework.beans.factory.SmartInitializingSingleton
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.context.ApplicationContext
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

@AutoConfiguration
class MaskinportenAnnotationAsserter(
    private val context: ApplicationContext,
) : SmartInitializingSingleton {
    override fun afterSingletonsInstantiated() {
        val protectedMappings = context
            .getBeansOfType(RequestMappingHandlerMapping::class.java)
            .values
            .flatMap { mapping ->
                mapping.handlerMethods.entries
                    .filter { (_, handler) -> handler.maskinportenAnnotation != null }
                    .map { (requestMapping, handler) -> "$requestMapping -> $handler" }
            }

        if (protectedMappings.isEmpty()) return

        val interceptors = context.getBeansOfType(MaskinportenValidatorHandlerInterceptor::class.java)
        val configurers = context.getBeansOfType(MaskinportenValidatorInterceptorConfigurer::class.java)
        check(interceptors.isNotEmpty() && configurers.isNotEmpty()) {
            MISSING_ANNOTATION_MESSAGE + protectedMappings.joinToString("\n")
        }
    }

    companion object {
        const val MISSING_ANNOTATION_MESSAGE = "Endpoints require Maskinporten validation, but its interceptor or MVC configurer is missing. Enable @EnableMaskinportenValidation.\n"
    }
}
