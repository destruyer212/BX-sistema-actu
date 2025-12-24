package com.factura.sistemafactura.controller.almacen;

import com.factura.sistemafactura.service.almacen.StockEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/stock")
@PreAuthorize("hasAuthority('BAJO_STOCK_VER')")
public class StockEventController {

    private final StockEventPublisher publisher;

    public StockEventController(StockEventPublisher publisher) {
        this.publisher = publisher;
    }

    @GetMapping(path = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents() {
        return publisher.subscribe();
    }
}
