package no.nav.pensjonsamhandling.maskinporten.validation.interceptor

import com.nimbusds.jose.proc.BadJOSEException
import com.nimbusds.jwt.JWT
import com.nimbusds.jwt.JWTParser
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import no.nav.pensjonsamhandling.maskinporten.validation.MaskinportenValidator
import no.nav.pensjonsamhandling.maskinporten.validation.MaskinportenValidator.Companion.PID_CLAIM
import no.nav.pensjonsamhandling.maskinporten.validation.annotation.Consent
import no.nav.pensjonsamhandling.maskinporten.validation.annotation.Maskinporten
import no.nav.pensjonsamhandling.maskinporten.validation.consent.RequestAwareConsentValidator
import no.nav.pensjonsamhandling.maskinporten.validation.exceptions.MissingAuthorizationHeaderException
import no.nav.pensjonsamhandling.maskinporten.validation.exceptions.MissingConsentException
import no.nav.pensjonsamhandling.maskinporten.validation.exceptions.MissingScopeException
import no.nav.pensjonsamhandling.maskinporten.validation.exceptions.NonBearerAuthorizationException
import no.nav.pensjonsamhandling.maskinporten.validation.orgno.RequestAwareOrganisationValidator
import no.nav.pensjonsamhandling.maskinporten.validation.pid.RequestAwarePidValidator
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.BeanExpressionException
import org.springframework.http.HttpStatus.FORBIDDEN
import org.springframework.http.HttpStatus.UNAUTHORIZED
import org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.method.HandlerMethod
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.HandlerInterceptor
import java.text.ParseException

class MaskinportenValidatorHandlerInterceptor(
    private val maskinportenValidator: List<MaskinportenValidator>,
    private val organisationValidators: List<RequestAwareOrganisationValidator>,
    private val pidValidators: List<RequestAwarePidValidator>,
    private val consentValidators: List<RequestAwareConsentValidator>,
) : HandlerInterceptor {

    override fun preHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any
    ) = when {
        handler !is HandlerMethod -> true
        handler.maskinportenAnnotation?.preHandle(request) ?: true -> true
        else -> throw ResponseStatusException(FORBIDDEN)
    }

    private fun Maskinporten.preHandle(request: HttpServletRequest) = try {
        LOG.debug("Received request for: {}", request.requestURI)
        val env = maskinportenValidator.firstOrNull { it.environment.baseURL.toString() == request.bearerToken.jwtClaimsSet.issuer }
            ?: maskinportenValidator.first()
        val jwt = request.bearerToken
        try {
            env(
                token = jwt,
                requiredScope = scope,
                requiredConsent = consent.value.takeUnless { it.isBlank() },
                organisationValidator = organisationValidator,
                pidValidator = pidValidator,
                consentValidator = consent.consentValidator,
                o = request
            ).apply {
                if(accepted) {
                    LOG.debug("Accepted.")
                    RequestContextHolder.currentRequestAttributes().apply {
                        if (pid != null) setAttribute("clientPid", pid!!, SCOPE_REQUEST)
                        if (consentingPid != null) setAttribute("consentingPid", consentingPid!!, SCOPE_REQUEST)
                        setAttribute("orgno", orgno, SCOPE_REQUEST)
                    }
                }
                else LOG.debug("Rejected.")
            }.accepted
        } catch (e: BadJOSEException) {
            LOG.warn("Received invalid token with issuer: ${jwt.jwtClaimsSet.issuer}.", e)
            throw ResponseStatusException(UNAUTHORIZED, "Invalid token", e)
        }
    } catch (e: MissingScopeException) {
        LOG.warn("Missing required scope.", e)
        throw ResponseStatusException(FORBIDDEN)
    } catch (e: MissingConsentException) {
        LOG.warn("Missing required consent.", e)
        throw ResponseStatusException(FORBIDDEN)
    } catch (e: MissingAuthorizationHeaderException) {
        LOG.warn("Missing authorization header.", e)
        throw ResponseStatusException(UNAUTHORIZED)
    } catch (e: NonBearerAuthorizationException) {
        LOG.warn("Non bearer authorization header.", e)
        throw ResponseStatusException(UNAUTHORIZED)
    } catch (e: ParseException) {
        LOG.warn("Failed to parse bearer token.", e)
        throw ResponseStatusException(UNAUTHORIZED)
    }
    catch (e: Exception) {
        try {
            val claims = request.bearerToken.jwtClaimsSet.toJSONObject()
            if (claims.containsKey(PID_CLAIM)) claims[PID_CLAIM] = "***********"
            LOG.warn("Failed to validate token.\nToken claims:\n{}.", claims, e)
        } catch (e: Exception) {
            LOG.error("Unknown exception parsing token.", e)
        }
        throw ResponseStatusException(UNAUTHORIZED)
    }

    private val HandlerMethod.maskinportenAnnotation: Maskinporten?
        get() = getMethodAnnotation(Maskinporten::class.java)
            ?: beanType.maskinportenAnnotation

    private val Class<*>.maskinportenAnnotation: Maskinporten?
        get() = getAnnotation(Maskinporten::class.java)
            ?: superclass?.maskinportenAnnotation

    private val Maskinporten.organisationValidator: RequestAwareOrganisationValidator
        get() = organisationValidators.firstOrNull(orgValidatorClass::isInstance)
            ?.also { LOG.debug("Orgnr validator: {}", it::class.qualifiedName) }
            ?: throw BeanExpressionException("No bean of type $orgValidatorClass exists. Did you remember to annotate the class as a @Component?")

    private val Maskinporten.pidValidator: RequestAwarePidValidator
        get() = pidValidators.firstOrNull(pidValidatorClass::isInstance)
            ?.also { LOG.debug("PID validator: {}", it::class.qualifiedName) }
            ?: throw BeanExpressionException("No bean of type $pidValidatorClass exists. Did you remember to annotate the class as a @Component?")

    private val Consent.consentValidator: RequestAwareConsentValidator
        get() = consentValidators.firstOrNull(consentValidatorClass::isInstance)
            ?.also { LOG.debug("Consent validator: {}", it::class.qualifiedName) }
            ?: throw BeanExpressionException("No bean of type $consentValidatorClass exists. Did you remember to annotate the class as a @Component?")

    private val HttpServletRequest.bearerToken: JWT
        get() = JWTParser.parse(authorizationHeader.bearerToken)

    private val HttpServletRequest.authorizationHeader: String
        get() = headerNames.toList().firstOrNull { it.equals("authorization", ignoreCase = true) }
            ?.let { getHeader(it) }
            ?: throw MissingAuthorizationHeaderException(headerNames.toList())

    private val String.bearerToken: String
        get() = substringBefore(' ', "No prefix").let {
            if (it.equals("Bearer", ignoreCase = true)) substringAfter(' ')
            else throw NonBearerAuthorizationException(it)
        }

    companion object {
        val LOG: Logger = LoggerFactory.getLogger(MaskinportenValidatorHandlerInterceptor::class.java)
    }
}
