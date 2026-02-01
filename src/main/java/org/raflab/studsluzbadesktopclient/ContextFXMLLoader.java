package org.raflab.studsluzbadesktopclient;

import javafx.fxml.FXMLLoader;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.net.URL;

@Component
public class ContextFXMLLoader {
	private final ConfigurableApplicationContext ctx;
	public ContextFXMLLoader(ConfigurableApplicationContext ctx) { this.ctx = ctx; }
	public FXMLLoader get(URL url) {
		FXMLLoader l = new FXMLLoader(url);
		l.setControllerFactory(ctx::getBean);
		return l;
	}
	public FXMLLoader get(String classpath) {
		return get(this.getClass().getResource(classpath));
	}
}
