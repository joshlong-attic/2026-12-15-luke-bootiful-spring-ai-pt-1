package com.example.di;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.lang.annotation.*;
import java.util.Map;

@SpringBootApplication
public class DiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiApplication.class, args);
    }

    static final String APPLE = "apple";
    static final String GOOGLE = "google";

    @Bean
    ApplicationRunner runner(
            MarketConfiguraton marketConfiguraton
      /*      @Apple Market appStore,
            @Google Market googleAppStore*/,
            Map<String, Market> markets) {
        return _ -> {

            IO.println("about to call the bean method! ");
            IO.println("google: " + marketConfiguraton.googlePlayMarket(null));
            IO.println("apple: " + marketConfiguraton.appStoreMarket());

            markets.forEach((k, v) -> IO.println(k + " : " + v));
        };
    }

}

@Configuration
class MarketConfiguraton {
    //
    @Bean
//(name = DiApplication.APPLE)
    AppStoreMarket appStoreMarket() {
        return new AppStoreMarket();
    }

    //    @Google
    @Bean
//(name = DiApplication.GOOGLE)
    GooglePlayMarket googlePlayMarket( Environment environment) {
        IO.println("user.name=" + environment.getProperty("user.name"));
        return new GooglePlayMarket();
    }
}

//@Component
//@Apple
class AppStoreMarket implements Market {
}

//@Component
//@Google
class GooglePlayMarket implements Market {
}

interface Market {

}

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
@Qualifier
@interface Apple {
}

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
@Qualifier
@interface Google {
    String value() default "";
}
