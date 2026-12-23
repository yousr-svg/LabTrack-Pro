package com.labtrack.app;

import com.labtrack.controller.Desktop;
import javafx.application.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.stage.Stage;

public class Main {
  public static void main(String[] args) {
    Application.launch(App.class, args);
  }

  public static class App extends Application {
    public void start(Stage stage) throws Exception {
      var loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
      var scene = new Scene(loader.load(), 1300, 780);
      scene.getStylesheets().add(getClass().getResource("/css/main.css").toExternalForm());
      stage.setTitle("LabTrack Pro  •  EMSI");
      stage.setScene(scene);
      stage.setMinWidth(1060);
      stage.setMinHeight(650);
      ((Desktop) loader.getController()).start(stage);
      stage.show();
      stage.setMaximized(true);
    }
  }
}
