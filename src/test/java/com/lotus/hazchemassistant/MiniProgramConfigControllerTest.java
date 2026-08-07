package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.modules.miniprogram.config.MiniProgramProperties;
import com.lotus.hazchemassistant.modules.miniprogram.controller.MiniProgramConfigController;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MiniProgramConfigControllerTest {

    @Test
    void returnsConfiguredTestVersionVisibility() throws Exception {
        MiniProgramProperties properties = new MiniProgramProperties();
        properties.setShowTestVersion(true);
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new MiniProgramConfigController(properties))
                .build();

        mockMvc.perform(get("/mini-program/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.showTestVersion").value(true));
    }
}
