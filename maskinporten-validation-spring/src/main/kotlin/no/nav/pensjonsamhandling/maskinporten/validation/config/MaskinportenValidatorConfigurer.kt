package no.nav.pensjonsamhandling.maskinporten.validation.config

import no.nav.pensjonsamhandling.maskinporten.validation.MaskinportenValidator
import no.nav.pensjonsamhandling.maskinporten.validation.consent.RequestAwareConsentValidator
import no.nav.pensjonsamhandling.maskinporten.validation.consent.RequestAwareConsentValidator.NoopConsentValidator
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorHandlerInterceptor
import no.nav.pensjonsamhandling.maskinporten.validation.interceptor.MaskinportenValidatorInterceptorConfigurer
import no.nav.pensjonsamhandling.maskinporten.validation.orgno.RequestAwareOrganisationValidator
import no.nav.pensjonsamhandling.maskinporten.validation.orgno.RequestAwareOrganisationValidator.NoopOrganisationValidator
import no.nav.pensjonsamhandling.maskinporten.validation.pid.RequestAwarePidValidator
import no.nav.pensjonsamhandling.maskinporten.validation.pid.RequestAwarePidValidator.NoopPidValidator
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.EnableWebMvc
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@EnableWebMvc
@Configuration
@EnableConfigurationProperties(MaskinportenValidatorProperties::class)
@ConditionalOnMissingClass("no.nav.pensjonsamhandling.maskinporten.validation.test.MaskinportenValidatorAutoConfiguration")
class MaskinportenValidatorConfigurer(
    internal val properties: MaskinportenValidatorProperties,
) : WebMvcConfigurer {
    @Bean
    fun maskinportenValidator() = listOfNotNull(
        MaskinportenValidator(
            environment = properties.environment,
            proxy = properties.proxy,
            permitAll = properties.permitAll,
            requirePid = properties.requirePid,
            requireConsent = properties.requireConsent
        ),
        if(properties.environment == Environment.Ver2) MaskinportenValidator(
            environment = Environment.Dev,
            proxy = properties.proxy,
            permitAll = properties.permitAll,
            requirePid = properties.requirePid,
            requireConsent = properties.requireConsent
        ) else null
    )

    @Bean
    fun noopOrganisationValidator() = NoopOrganisationValidator()

    @Bean
    fun noopPidValidator() = NoopPidValidator()

    @Bean
    fun noopConsentValidator() = NoopConsentValidator()

    @Bean
    fun maskinportenValidatorHandlerInterceptor(
        maskinportenValidator: List<MaskinportenValidator>,
        organisationValidators: List<RequestAwareOrganisationValidator>,
        pidValidators: List<RequestAwarePidValidator>,
        consentValidators: List<RequestAwareConsentValidator>
    ) = MaskinportenValidatorHandlerInterceptor(maskinportenValidator, organisationValidators, pidValidators, consentValidators)

    @Bean
    fun maskinportenValidatorHandlerInterceptorConfigurer(maskinportenValidatorHandlerInterceptor: MaskinportenValidatorHandlerInterceptor) =
        MaskinportenValidatorInterceptorConfigurer(maskinportenValidatorHandlerInterceptor)
}
