package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.annotation.Maskinporten
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorHandlerInterceptor
import org.springframework.beans.factory.NoSuchBeanDefinitionException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.getBean
import org.springframework.beans.factory.getBeansWithAnnotation
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.context.ApplicationContext
import kotlin.reflect.full.functions
import kotlin.reflect.full.hasAnnotation

@AutoConfiguration
class MaskinportenAnnotationAsserter {

    @Autowired
    fun throwIfMissingInterceptor(context: ApplicationContext) {
        if (context.anyBeanAnnotated || context.anyMappingAnnotated) try {
            context.getBean<MaskinportenValidatorHandlerInterceptor>()
        } catch (_: NoSuchBeanDefinitionException) {
            throw IllegalStateException(MISSING_ANNOTATION_MESSAGE)
        }
    }

    private val ApplicationContext.anyBeanAnnotated: Boolean
        get() = getBeansWithAnnotation<Maskinporten>().isNotEmpty()

    private val ApplicationContext.anyMappingAnnotated: Boolean
        get() = beanDefinitionNames.any { beanName ->
            getBean(beanName)::class.functions.any {
                it.hasAnnotation<Maskinporten>()
            }
        }

    companion object {
        const val MISSING_ANNOTATION_MESSAGE = "Endpoints are configured for security with Maskinporten, but interceptor has not been enabled with @EnableMaskinportenValidation."
    }
}
