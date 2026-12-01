package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorHandlerInterceptor
import org.springframework.beans.factory.NoSuchBeanDefinitionException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.getBean
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Configuration

@Configuration
class SecurityAsserter {

    @Autowired
    fun throwIfMissingInterceptor(context: ApplicationContext) {
        try {
            context.getBean<MaskinportenValidatorHandlerInterceptor>()
        }
        catch (_: NoSuchBeanDefinitionException) {
            throw IllegalStateException(MISSING_ANNOTATION_MESSAGE)
        }
    }

    companion object {
        const val MISSING_ANNOTATION_MESSAGE = "Endpoints are configured for security with Maskinporten, but interceptor has not been enabled with @EnableMaskinportenValidation."
    }
}
