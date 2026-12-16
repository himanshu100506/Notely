package com.notely;

import com.notely.controller.LoginView;
import com.notely.dao.DatabaseConnection;
import com.notely.dao.SchemaMigrator;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import java.sql.Connection;

public class App extends Application {
 @Override public void start(Stage stage) {
  try{DatabaseConnection.loadConfigOrThrow();try(Connection c=DatabaseConnection.getConnection()){SchemaMigrator.migrate(c);}}
  catch(Exception e){System.err.println("Notely startup database failure: "+e.getMessage());Alert a=new Alert(Alert.AlertType.ERROR,"Notely could not connect to or migrate its database. Check db.properties and database availability.");a.setHeaderText("Database unavailable");a.showAndWait();stage.close();return;}
  new LoginView(stage).show();
 }
 public static void main(String[] args){launch(args);}
}
