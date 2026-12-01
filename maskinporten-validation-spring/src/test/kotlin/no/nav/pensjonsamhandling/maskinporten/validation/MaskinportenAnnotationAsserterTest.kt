package no.nav.pensjonsamhandling.maskinporten.validation

import no.nav.pensjonsamhandling.maskinporten.validation.MaskinportenAnnotationAsserter.Companion.MISSING_ANNOTATION_MESSAGE
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.BeanCreationException
import org.springframework.boot.test.context.runner.ApplicationContextRunner

internal class MaskinportenAnnotationAsserterTest {

    @Test
    fun `Aborts boot on missing interceptor for annotated controller`() {
        ApplicationContextRunner().withUserConfiguration(AnnotatedClassTestController::class.java, MaskinportenAnnotationAsserter::class.java).run { context ->
            assertThatThrownBy { throw context.startupFailure }
                .isInstanceOf(BeanCreationException::class.java)
                .cause()
                .isInstanceOf(IllegalStateException::class.java)
                .hasMessage(MISSING_ANNOTATION_MESSAGE)
        }
    }

    @Test
    fun `Aborts boot on missing interceptor for annotated mapping`() {
        ApplicationContextRunner().withUserConfiguration(AnnotatedMappingTestController::class.java, MaskinportenAnnotationAsserter::class.java).run { context ->
            assertThatThrownBy { throw context.startupFailure }
                .isInstanceOf(BeanCreationException::class.java)
                .cause()
                .isInstanceOf(IllegalStateException::class.java)
                .hasMessage(MISSING_ANNOTATION_MESSAGE)
        }
    }
}
