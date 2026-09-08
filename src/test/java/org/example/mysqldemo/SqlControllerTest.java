package org.example.mysqldemo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class SqlControllerTest {

    private static final String FULL_SQL = "select age from user where age > 10 and age < 13";
    private static final String NO_SPACE_SQL = "select age from user where age>10 and age<13";
    private static final String TRUNCATED_SQL = "select age from user where age > 10 and age";

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void selectWithFormParam() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("sql", FULL_SQL))
                .andExpect(status().isOk());
    }

    @Test
    public void selectWithPlainBody() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(FULL_SQL))
                .andExpect(status().isOk());
    }

    @Test
    public void selectWithSqlPrefixedPlainBody() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("sql=" + FULL_SQL))
                .andExpect(status().isOk());
    }

    @Test
    public void selectMissingSqlReturns400() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void selectWithoutSpacesAroundOperators() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("sql", NO_SPACE_SQL))
                .andExpect(status().isOk());
    }

    @Test
    public void selectTruncatedWhereReturns400() throws Exception {
        mockMvc.perform(post("/select")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("sql", TRUNCATED_SQL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    public void selectAgeShortcut() throws Exception {
        mockMvc.perform(post("/selectAge"))
                .andExpect(status().isOk());
    }
}
