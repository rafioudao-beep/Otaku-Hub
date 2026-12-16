module com.otakuhub {
    requires javafx.controls;
    requires javafx.fxml;

    requires okhttp3;
    requires com.google.gson;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome5;

    opens com.otakuhub to javafx.fxml;
    opens com.otakuhub.controller to javafx.fxml;
    
    exports com.otakuhub;
    exports com.otakuhub.model;
    exports com.otakuhub.service;
    exports com.otakuhub.navigation;
}