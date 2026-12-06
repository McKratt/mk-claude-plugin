package com.acme.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void should_return_201_when_the_request_is_valid() throws Exception {
        // Arrange
        given(orderService.place("c-1")).willReturn(java.util.UUID.randomUUID());

        // Act / Assert
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerId":"c-1"}"""))
                .andExpect(status().isCreated());
    }
}
