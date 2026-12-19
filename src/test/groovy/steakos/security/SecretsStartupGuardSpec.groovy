// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.security

import spock.lang.Specification

class SecretsStartupGuardSpec extends Specification {

    def "production rejects missing and known-weak secrets"() {
        expect:
        ProductionSecrets.problems(null, null, null, null).size() == 4
        ProductionSecrets.problems('steakos-dev-only-change-me!!', 'a1b2c3d4e5f60718', 'steakos',
                'dev-remember-me-key-not-for-production-use!!')
        !ProductionSecrets.problems(good, goodSalt, good, good).isEmpty() == false
    }

    def "messages do not echo the secret"() {
        when:
        String text = ProductionSecrets.problems('steakos-dev-only-change-me!!', 'aa', 'steakos', 'short').join(' ')

        then:
        !text.contains('steakos-dev-only')
        !text.contains('a1b2c3d4')
        text.contains('STEAKOS_FIELD_ENCRYPTION_PASSWORD')
        text.contains('STEAKOS_DB_PASSWORD')
        text.contains('STEAKOS_REMEMBER_ME_KEY')
    }

    def "a long unique salt and secrets pass"() {
        expect:
        ProductionSecrets.problems(good, goodSalt, good, good).isEmpty()
    }

    def "production startup fails when a secret is missing, short, or a dev default"() {
        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith(null, goodSalt, good, good), null)

        then:
        thrown(IllegalStateException)

        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith('short-secret', goodSalt, good, good), null)

        then:
        thrown(IllegalStateException)

        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith(
                'steakos-dev-only-change-me!!', 'a1b2c3d4e5f60718', 'steakos',
                'dev-remember-me-key-not-for-production-use!!'), null)

        then:
        thrown(IllegalStateException)
    }

    def "a salt that is not hex fails"() {
        expect:
        !ProductionSecrets.problems(good, 'zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz', good, good).isEmpty()
    }

    def "the startup refusal does not echo the secret"() {
        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith(
                'steakos-dev-only-change-me!!', goodSalt, good, good), null)

        then:
        def e = thrown(IllegalStateException)
        !e.message.contains('steakos-dev-only')
        e.message.contains('STEAKOS_FIELD_ENCRYPTION_PASSWORD')
    }

    def "production startup accepts strong unique secrets"() {
        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith(good, goodSalt, good, good), null)

        then:
        notThrown(IllegalStateException)
    }

    def "a non-production environment does not refuse weak secrets"() {
        when:
        new SecretsStartupGuard().postProcessEnvironment(envWith(null, null, null, null, ['development']), null)

        then:
        notThrown(IllegalStateException)
    }

    private org.springframework.core.env.ConfigurableEnvironment envWith(
            String password, String salt, String db, String remember, List<String> profiles = ['production']) {
        def env = Stub(org.springframework.core.env.ConfigurableEnvironment)
        env.activeProfiles >> (profiles as String[])
        env.getProperty('steakos.encryption.password') >> password
        env.getProperty('steakos.encryption.salt') >> salt
        env.getProperty('dataSource.password') >> db
        env.getProperty('steakos.security.rememberMeKey') >> remember
        env
    }

    private static String good = '0123456789abcdef0123456789abcdef'
    private static String goodSalt = '0123456789abcdef0123456789abcdef'
}
