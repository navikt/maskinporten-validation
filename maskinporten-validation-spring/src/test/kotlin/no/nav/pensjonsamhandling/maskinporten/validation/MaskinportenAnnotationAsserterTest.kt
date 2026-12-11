package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.MaskinportenAnnotationAsserter.Companion.MISSING_ANNOTATION_MESSAGE
import no.nav.pensjonsamhandling.maskinporten.validation.annotation.Maskinporten
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorHandlerInterceptor
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorInterceptorConfigurer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.WebApplicationContextRunner
import org.springframework.context.annotation.*
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.config.annotation.EnableWebMvc
import java.util.concurrent.atomic.AtomicInteger

internal class MaskinportenAnnotationAsserterTest {

    private val runner = WebApplicationContextRunner()
        .withUserConfiguration(MvcConfiguration::class.java, MaskinportenAnnotationAsserter::class.java)

    @Test
    fun `fails for an annotated controller without the interceptor or configurer`() {
        runner.withUserConfiguration(AnnotatedClassTestController::class.java).run { context ->
            assertThat(context.startupFailure)
                .isNotNull
                .hasStackTraceContaining(MISSING_ANNOTATION_MESSAGE)
                .hasStackTraceContaining("/bogus")
        }
    }

    @Test
    fun `fails for an annotated mapping without the interceptor or configurer`() {
        runner.withUserConfiguration(AnnotatedMappingTestController::class.java).run { context ->
            assertThat(context.startupFailure)
                .isNotNull
                .hasStackTraceContaining(MISSING_ANNOTATION_MESSAGE)
                .hasStackTraceContaining("/bogus")
        }
    }

    @Test
    fun `fails when interceptor exists without its MVC configurer`() {
        runner.withUserConfiguration(ProtectedController::class.java, InterceptorConfiguration::class.java).run { context ->
            assertThat(context.startupFailure)
                .isNotNull
                .hasStackTraceContaining(MISSING_ANNOTATION_MESSAGE)
                .hasStackTraceContaining("/protected")
        }
    }

    @Test
    fun `detects an inherited handler on an annotated controller`() {
        runner.withUserConfiguration(InheritedController::class.java).run { context ->
            assertThat(context.startupFailure)
                .isNotNull
                .hasStackTraceContaining(MISSING_ANNOTATION_MESSAGE)
                .hasStackTraceContaining("/inherited")
        }
    }

    @Test
    fun `allows unprotected mappings without validation beans`() {
        runner.withUserConfiguration(PublicController::class.java).run { context ->
            assertThat(context.startupFailure).isNull()
        }
    }

    @Test
    fun `registered interceptor rejects a request without a token`() {
        runner.withUserConfiguration(
            ProtectedController::class.java,
            InterceptorConfiguration::class.java,
            ConfigurerConfiguration::class.java,
        ).run { context ->
            assertThat(context.startupFailure).isNull()
            MockMvcBuilders.webAppContextSetup(context.sourceApplicationContext).build()
                .perform(get("/protected"))
                .andExpect(status().isUnauthorized)
        }
    }

    @Test
    fun `does not initialize unrelated lazy or request scoped beans`() {
        lazyCreations.set(0)
        runner.withUserConfiguration(
            PublicController::class.java,
            UnrelatedBeans::class.java,
        ).run { context ->
            assertThat(context.startupFailure).isNull()
            assertThat(lazyCreations.get()).isZero()
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    class MvcConfiguration

    @Configuration(proxyBeanMethods = false)
    class InterceptorConfiguration {
        @Bean
        fun interceptor() = MaskinportenValidatorHandlerInterceptor(
            emptyList(), emptyList(), emptyList(), emptyList(),
        )
    }

    @Configuration(proxyBeanMethods = false)
    class ConfigurerConfiguration {
        @Bean
        fun configurer(@Suppress("SpringJavaInjectionPointsAutowiringInspection") interceptor: MaskinportenValidatorHandlerInterceptor) =
            MaskinportenValidatorInterceptorConfigurer(interceptor)
    }

    @RestController
    class ProtectedController {
        @GetMapping("/protected")
        @Maskinporten("test:scope")
        fun protectedEndpoint() = "protected"
    }

    open class BaseController {
        @GetMapping("/inherited")
        fun inherited() = @Suppress("SpringMVCViewInspection") "inherited"
    }

    @RestController
    @Maskinporten("test:scope")
    class InheritedController : BaseController()

    @RestController
    class PublicController {
        @GetMapping("/public")
        fun publicEndpoint() = "public"
    }

    @Configuration(proxyBeanMethods = false)
    class UnrelatedBeans {
        @Bean
        @Lazy
        fun lazyBean(): LazyBean {
            lazyCreations.incrementAndGet()
            return LazyBean()
        }

        @Bean
        @Scope(value = "request", proxyMode = ScopedProxyMode.NO)
        fun requestBean() = RequestBean()
    }

    class LazyBean
    class RequestBean

    companion object {
        private val lazyCreations = AtomicInteger()
    }
}
