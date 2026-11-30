package exam.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

@Configuration
class Routes {
    @Bean
    RouteLocator apiRoutes(RouteLocatorBuilder builder) {
        var routes = builder.routes();
        add(routes, "customer", "/api/customers");
        add(routes, "inventory", "/api/categories", "/api/products");
        add(routes, "order", "/api/orders");
        routes.route("analytics", r -> r.path("/api/analytics/orders").and().method(HttpMethod.GET)
                .uri("lb://analytics"));
        return routes.build();
    }

    private void add(RouteLocatorBuilder.Builder routes, String service, String... paths) {
        String[] patterns = java.util.Arrays.stream(paths)
                .flatMap(p -> java.util.stream.Stream.of(p, p + "/**")).toArray(String[]::new);
        routes.route(service + "-read", r -> r.path(patterns).and().method(HttpMethod.GET)
                .uri("lb://" + service + "-query"));
        routes.route(service + "-write", r -> r.path(patterns).and().method(HttpMethod.POST, HttpMethod.PATCH)
                .uri("lb://" + service + "-command"));
    }
}
