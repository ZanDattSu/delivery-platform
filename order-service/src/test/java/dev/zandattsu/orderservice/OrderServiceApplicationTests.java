package dev.zandattsu.orderservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderServiceApplicationTests {

    private static final String CREATE_ORDER_REQUEST = """
            {
              "customerId": "8b9580fa-f471-4212-b1b0-2f7caf6adbef",
              "address": "Moscow, Tverskaya 7",
              "items": [
                {
                  "itemId": "d1dce0d1-d70b-4ace-a4f2-10ac2754d0c0",
                  "quantity": 2,
                  "name": "Pepperoni Pizza 30cm"
                },
                {
                  "itemId": "cb350f6f-35e7-4eb5-b5c4-4297c7f0fd2d",
                  "quantity": 1,
                  "name": "Caesar Salad"
                }
              ]
            }""";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void createOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .content(CREATE_ORDER_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andDo(print());
    }

    @Test
    void getOrderById() throws Exception {
        String orderJson = createOrderAndReturn();
        String orderId = JsonPath.read(orderJson, "$.id");

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andDo(print());
    }

    @Test
    void getOrderItemById() throws Exception {
        String orderJson = createOrderAndReturn();
        String orderItemId = JsonPath.read(orderJson, "$.items[0].id");

        mockMvc.perform(get("/api/orders/item/{id}", orderItemId))
                .andExpect(status().isOk())
                .andDo(print());
    }

    private String createOrderAndReturn() throws Exception {
        MvcResult mvcResult = mockMvc.perform(post("/api/orders")
                        .content(CREATE_ORDER_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        return mvcResult.getResponse().getContentAsString();
    }
}
