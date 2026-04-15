module com.example.leafiocsvredactor {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.controlsfx.controls;

    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;

    requires java.xml;


    opens com.example.leafiocsvredactor to javafx.fxml;
    exports com.example.leafiocsvredactor;
}