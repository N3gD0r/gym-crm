package org.n3gd0r.crm.gym.adapters.ports.in.web.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogMaskerTest {
    @Test
    void masksSecretJsonFieldsOnly() {
        assertThat(LogMasker.maskJson(
                "{\"username\":\"John.Smith\",\"password\":\"p\\\"w\",\"oldPassword\" : \"a\",\"newPassword\":\"b\","
                        + "\"accessToken\":\"x.y.z\"}"))
                .isEqualTo("{\"username\":\"John.Smith\",\"password\":\"****\",\"oldPassword\" : \"****\","
                        + "\"newPassword\":\"****\",\"accessToken\":\"****\"}");
        assertThat(LogMasker.maskJson("<empty>")).isEqualTo("<empty>");
        assertThat(LogMasker.maskJson(null)).isNull();
    }

    @Test
    void masksPasswordQueryParameters() {
        assertThat(LogMasker.maskQuery("username=John.Smith&password=secret&x=1"))
                .isEqualTo("username=John.Smith&password=****&x=1");
        assertThat(LogMasker.maskQuery("password=secret")).isEqualTo("password=****");
        assertThat(LogMasker.maskQuery("oldpassword=keep")).isEqualTo("oldpassword=keep");
        assertThat(LogMasker.maskQuery(null)).isNull();
    }
}
