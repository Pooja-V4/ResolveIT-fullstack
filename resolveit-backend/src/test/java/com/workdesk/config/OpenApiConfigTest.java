package com.workdesk.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void workdeskOpenApi_shouldDefineMetadataAndBearerAuthScheme() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openApi = config.workdeskOpenApi();

        assertThat(openApi.getInfo().getTitle()).contains("WORKDESK");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("v1.0.0");
        assertThat(openApi.getComponents().getSecuritySchemes())
                .containsKey(OpenApiConfig.SECURITY_SCHEME_NAME);
        assertThat(openApi.getComponents().getSecuritySchemes()
                .get(OpenApiConfig.SECURITY_SCHEME_NAME).getScheme()).isEqualTo("bearer");
    }
}
