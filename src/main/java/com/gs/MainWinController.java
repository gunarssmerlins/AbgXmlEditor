package com.gs;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.embed.swing.SwingFXUtils;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.nio.file.*;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class MainWinController implements Initializable {
    @FXML private Button sentToFX;
    @FXML private Button saveFX;

    @FXML private Label jobIDFX;
    @FXML private TextField stepCountFX;
    @FXML private TextField windingTypeFX;
    @FXML private TextField runLengthFX;
    @FXML private TextField innerCoreDiameterFX;
    @FXML private TextField labelRepeatFX;
    @FXML private TextField backScoreWidthFX;
    @FXML private TextField slitsQuantityFX;
    @FXML private TextField materialFX;
    @FXML private TextField laserFileFX;
    @FXML private Label statusFX;
    @FXML private ImageView pdfPreviewFX;
    @FXML private TextField filterPdfFX;
    @FXML private ListView<String> pdfListFX;
    @FXML private ChoiceBox<String> matChoiceFX;

    private final ObservableList<String> pdfItems = FXCollections.observableArrayList();

    @FXML private Button CopyPdfsFX;

    @FXML private TextField filterFieldFX;
    @FXML private Button clearXmlFilter;
    @FXML private ListView<String> xmlList;

    private FilteredList<String> filteredPdfItems;

    ConfigLoader config = new ConfigLoader();

    public MainWinController() throws Exception {
    }

    private Path DESTINATION_FOLDER;
    private Path AbgXmlFolder;
    private String PDF_FOLDER;
    private String PDF_DESTINATION_FOLDER;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        //config ielāde
        DESTINATION_FOLDER = Paths.get(config.get("DESTINATION_FOLDER"));
        AbgXmlFolder = Paths.get(config.get("AbgXmlFolder"));
        PDF_FOLDER = config.get("PDF_FOLDER");
        PDF_DESTINATION_FOLDER = config.get("PDF_DESTINATION_FOLDER");

        materialFX.setVisible(false);

        matChoiceFX.getItems().addAll(
                "",
                "PP",
                "PP removable",
                "PP Washable",
                "PP Caursp",
                "PP Sudraba",
                "Papirs Coated",
                "Papirs Uncoated",
                "Papirs Washable Castgloss WSA 90-FSC",
                "Papirs ar Removable līmi",
                "Thermal Top",
                "Fleur de coton ivoire",
                "Avery Dennison S8001-BG42WH",
                "Rafla cover Matt"
        );

        // XML list
        filteredItems = new FilteredList<>(items, s -> true);
        xmlList.setItems(filteredItems);

        filterFieldFX.textProperty().addListener((obs, oldValue, newValue) -> {

            String filter = newValue == null ? "" : newValue.toLowerCase();

            filteredItems.setPredicate(fileName -> {

                if (filter.isEmpty()) {
                    return true;
                }

                return fileName.toLowerCase().contains(filter);
            });
        });

        loadFiles();
        watchFolder();

        // PDF list
        filteredPdfItems = new FilteredList<>(pdfItems, s -> true);
        filterPdfFX.textProperty().addListener((obs, oldVal, newVal) -> {
            String filter = newVal.toLowerCase();

            filteredPdfItems.setPredicate(fileName -> {
                if (filter.isEmpty()) return true;
                return fileName.toLowerCase().contains(filter);
            });
        });
        pdfListFX.setItems(filteredPdfItems);

        loadPdfFiles();
        watchPdfFolder();

        setupEventHandlers();
    }

    private void loadPdfFiles() {
        pdfItems.clear();

        Path folder = Paths.get(PDF_FOLDER);

        if (!Files.exists(folder)) {
            return;
        }

        try (Stream<Path> paths = Files.list(folder)) {
            paths
                    .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                    .map(p -> p.getFileName().toString())
                    .forEach(pdfItems::add);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void watchPdfFolder() {
        Path folder = Paths.get(PDF_FOLDER);

        try {
            WatchService watchService = FileSystems.getDefault().newWatchService();

            folder.register(
                    watchService,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_DELETE,
                    StandardWatchEventKinds.ENTRY_MODIFY
            );

            Thread watcherThread = new Thread(() -> {
                while (true) {
                    try {
                        WatchKey key = watchService.take();

                        for (WatchEvent<?> event : key.pollEvents()) {
                            Platform.runLater(this::loadPdfFiles);
                        }

                        key.reset();

                    } catch (InterruptedException e) {
                        return;
                    }
                }
            });

            watcherThread.setDaemon(true);
            watcherThread.start();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private final ObservableList<String> items = FXCollections.observableArrayList();
    private FilteredList<String> filteredItems;

    // XML failu saraksts ar filtrēšanu

    private void loadFiles() {
        Path folder = AbgXmlFolder;

        if (!Files.exists(folder)) return;

        try (Stream<Path> paths = Files.list(folder)) {

            List<String> newItems = paths
                    .filter(p -> p.toString().endsWith(".xml"))
                    .map(p -> p.getFileName().toString())
                    .collect(Collectors.toList());

            Platform.runLater(() -> items.setAll(newItems));

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void watchFolder() {
        Path folder = AbgXmlFolder;

        try {
            WatchService watchService = FileSystems.getDefault().newWatchService();

            folder.register(
                    watchService,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_DELETE,
                    StandardWatchEventKinds.ENTRY_MODIFY
            );

            Thread watcherThread = new Thread(() -> {
                while (true) {
                    try {
                        WatchKey key = watchService.take();

                        for (WatchEvent<?> event : key.pollEvents()) {
                            // refresh UI on FX thread
                            Platform.runLater(this::loadFiles);
                        }
                        key.reset();

                    } catch (InterruptedException e) {
                        return;
                    }
                }
            });

            watcherThread.setDaemon(true);
            watcherThread.start();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    String fullPath = "";
    private void setupEventHandlers() {
        xmlList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue != null && isValidXmlFile(newValue)) {
                        clearFields();
                        fullPath = AbgXmlFolder + File.separator + newValue;
                        loadAndParseXmlFile(fullPath);
                        statusFX.setText("Loaded: " + newValue);
                    }
                }
        );

        CopyPdfsFX.setOnAction(event -> {
            sendPdfToABG();
        });

        clearXmlFilter.setOnAction(event -> {
            filterFieldFX.setText("");
        });

        sentToFX.setOnAction(event -> {
            sendToABG();
        });

        saveFX.setOnAction(event -> {
            try {
                saveFile();
            } catch (Exception e) {
                statusFX.setText("Error: " + e.getMessage());
                throw new RuntimeException(e);
            }
        });

        pdfListFX.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                    if (newVal != null) {
                        showPdfPreview(newVal);
                    }
                }
        );
    }

    private boolean isValidXmlFile(String fileName) {
        return fileName != null &&
                !fileName.startsWith("No XML") &&
                !fileName.startsWith("Folder not found") &&
                fileName.toLowerCase().endsWith(".xml");
    }

    // xml parsings
    String xmlFails = "";
    private void loadAndParseXmlFile(String filePath) {
        xmlFails = "";
        try {
            File xmlFile = new File(filePath);
            if (!xmlFile.exists()) {
                System.err.println("File not found: " + filePath);
                statusFX.setText("File not found: " + filePath);
                return;
            }

            //ielasam xml faila saturu stringā
            try (Scanner myReader = new Scanner(xmlFile)) {
                while (myReader.hasNextLine()) {
                    xmlFails = xmlFails + "\n" + myReader.nextLine();
                }
            } catch (FileNotFoundException e) {
                System.out.println("Neizdevās paņemt failu.");
                statusFX.setText("Neizdevās paņemt failu.");
                e.printStackTrace();
            }
//            System.out.println("aktivais fails: " + xmlFails);

            // Create DocumentBuilder
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);

            // Normalize the XML structure
            doc.getDocumentElement().normalize();

            // Extract all the values
            String jobID = getJobID(doc);
            String stepCount = getStepCount(doc);
            String windingType = getWindingType(doc);
            String runLength = getRunLength(doc);
            String innerCoreDiameter = getInnerCoreDiameter(doc);
            String labelRepeat = getLabelRepeat(doc);
            String backScoreWidth = getBackScoreWidth(doc);
            String quantity = getQuantity(doc);
            String materialReference = getMaterialReference(doc);
            String laserFile = getLaserFile(doc);

            filterPdfFX.setText(laserFile);

            // Update the UI fields
            jobIDFX.setText(jobID);
            stepCountFX.setText(stepCount);
            windingTypeFX.setText(windingType);
            runLengthFX.setText(runLength);
            innerCoreDiameterFX.setText(innerCoreDiameter);
            labelRepeatFX.setText(labelRepeat);
            backScoreWidthFX.setText(backScoreWidth);
            slitsQuantityFX.setText(quantity);

            // šo ņemsim nost
            materialFX.setText(materialReference);

//            System.out.println("material reference: " + materialReference);
            if (materialReference == "SLACKER!"){matChoiceFX.setValue("");
                System.out.println("izpildās slakers");

            } else matChoiceFX.setValue(materialReference);

            laserFileFX.setText(laserFile);

            selectPdf(laserFile);

        } catch (Exception e) {
            System.err.println("Error parsing XML file: " + filePath);
            statusFX.setText("Error parsing XML file: " + filePath);
            e.printStackTrace();
        }
    }

    private void selectPdf(String pdfName) {
        if (pdfName == null || pdfName.isEmpty()) return;

        String normalized = pdfName.toLowerCase().replace(".pdf", "");

        for (String pdf : pdfItems) {
            String pdfNormalized = pdf.toLowerCase().replace(".pdf", "");

            if (pdfNormalized.equals(normalized) ||
                    pdfNormalized.contains(normalized)) {

                pdfListFX.getSelectionModel().select(pdf);
                pdfListFX.scrollTo(pdf);
                return;
            }
        }

        statusFX.setText("PDF not found for: " + pdfName);
    }

    //Saglabāt failu ar jaunajiem lielumiem
    private void saveFile() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(new File(fullPath));


        //jobInformation
        NodeList jobInfoList = document.getElementsByTagName("JobInformation");
        if (jobInfoList.getLength() > 0) {
            //StepCount
            Element StepCount = (Element) document.getElementsByTagName("JobInformation").item(0);
            StepCount.setAttribute("StepCount", stepCountFX.getText());
            //windingType
            Element WindingType = (Element) document.getElementsByTagName("JobInformation").item(0);
            WindingType.setAttribute("WindingType", windingTypeFX.getText());
        }

        //RunInformation
        NodeList runInfoList = document.getElementsByTagName("RunInformation");
        if (runInfoList.getLength() > 0) {
            //RunLength
            Element runInformation = (Element) document.getElementsByTagName("RunInformation").item(0);
            runInformation.setAttribute("RunLength", runLengthFX.getText());
        }

        //Core
        NodeList coreParams = document.getElementsByTagName("Core");
        if (coreParams.getLength() > 0) {
            //InnerCoreDiameter
            Element coreInformation = (Element) document.getElementsByTagName("Core").item(0);
            coreInformation.setAttribute("InnerCoreDiameter", innerCoreDiameterFX.getText());
            //OuterCoreDiameter
            coreInformation.setAttribute("OuterCoreDiameter", String.valueOf(Integer.valueOf(innerCoreDiameterFX.getText()) + 10));
        }

        //Label
        NodeList LabelList = document.getElementsByTagName("Label");
        if (LabelList.getLength() > 0) {
            //RunLength
            Element runInformation = (Element) document.getElementsByTagName("Label").item(0);
            runInformation.setAttribute("LabelRepeat", labelRepeatFX.getText());
        }

        //Slit
        NodeList SlitParams = document.getElementsByTagName("Slit");
        if (SlitParams.getLength() > 0) {
            //BackScoreWidth
            Element slitInformation = (Element) document.getElementsByTagName("Slit").item(0);
            slitInformation.setAttribute("BackScoreWidth", backScoreWidthFX.getText());

        }

        //Slits
        NodeList slitsList = document.getElementsByTagName("Slits");
        if (slitsList.getLength() > 0) {
            Element slits = (Element) slitsList.item(0);
            slits.setAttribute("Quantity", slitsQuantityFX.getText());
        }

        //LaserInformation
        NodeList laserInfoList = document.getElementsByTagName("LaserInformation");
        if (laserInfoList.getLength() > 0) {
            Element laserInfo = (Element) laserInfoList.item(0);
//            laserInfo.setAttribute("MaterialReference", materialFX.getText());
            laserInfo.setAttribute("MaterialReference", matChoiceFX.getValue());
            laserInfo.setAttribute("LaserFile", laserFileFX.getText());
        }


        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");

        //saglabā failu
        transformer.transform(new DOMSource(document), new StreamResult(new File(fullPath)));
        statusFX.setText("Saved: " + fullPath +
                ",\n StepCount: " + stepCountFX.getText() +
                ", WindingType: " + windingTypeFX.getText() +
                ", RunLength: " + runLengthFX.getText() +
                ", InnerCoreDiameter: " + innerCoreDiameterFX.getText() +
                ", labelRepeat: " + labelRepeatFX.getText() +
                ", backScoreWidthFX: " +  backScoreWidthFX.getText() +
                ", SlitsQuantity: " + slitsQuantityFX.getText() +
                ", Materiāls: " + materialFX.getText() +
                ", LaserFile: " + laserFileFX.getText()

        );
    }

    // Helper methods to extract specific values
    private String getJobID(Document doc) {
        try {
            Element jobInfo = (Element) doc.getElementsByTagName("JobInformation").item(0);
            if (jobInfo != null && jobInfo.hasAttribute("JobID")) {
                return jobInfo.getAttribute("JobID");
            }
        } catch (Exception e) {
            System.err.println("Error getting JobID: " + e.getMessage());
        }
        return "";
    }

    private String getStepCount(Document doc) {
        try {
            Element jobInfo = (Element) doc.getElementsByTagName("JobInformation").item(0);
            if (jobInfo != null && jobInfo.hasAttribute("StepCount")) {
                return jobInfo.getAttribute("StepCount");
            }
        } catch (Exception e) {
            System.err.println("Error getting StepCount: " + e.getMessage());
        }
        return "";
    }

    private String getWindingType(Document doc) {
        try {
            Element jobInfo = (Element) doc.getElementsByTagName("JobInformation").item(0);
            if (jobInfo != null && jobInfo.hasAttribute("WindingType")) {
                return jobInfo.getAttribute("WindingType");
            }
        } catch (Exception e) {
            System.err.println("Error getting WindingType: " + e.getMessage());
        }
        return "";
    }

    private String getRunLength(Document doc) {
        try {
            Element runInfo = (Element) doc.getElementsByTagName("RunInformation").item(0);
            if (runInfo != null && runInfo.hasAttribute("RunLength")) {
                return runInfo.getAttribute("RunLength");
            }
        } catch (Exception e) {
            System.err.println("Error getting RunLength: " + e.getMessage());
        }
        return "";
    }

    private String getInnerCoreDiameter(Document doc) {
        try {
            Element core = (Element) doc.getElementsByTagName("Core").item(0);
            if (core != null && core.hasAttribute("InnerCoreDiameter")) {
                return core.getAttribute("InnerCoreDiameter");
            }
        } catch (Exception e) {
            System.err.println("Error getting InnerCoreDiameter: " + e.getMessage());
        }
        return "";
    }

    private String getLabelRepeat(Document doc) {
        try {
            Element label = (Element) doc.getElementsByTagName("Label").item(0);
            if (label != null && label.hasAttribute("LabelRepeat")) {
                return label.getAttribute("LabelRepeat");
            }
        } catch (Exception e) {
            System.err.println("Error getting LabelRepeat: " + e.getMessage());
        }
        return "";
    }

    private String getBackScoreWidth(Document doc) {
        try {
            Element slit = (Element) doc.getElementsByTagName("Slit").item(0);
            if (slit != null && slit.hasAttribute("BackScoreWidth")) {
                return slit.getAttribute("BackScoreWidth");
            }
        } catch (Exception e) {
            System.err.println("Error getting BackScoreWidth: " + e.getMessage());
        }
        return "";
    }

    private String getQuantity(Document doc) {
        try {
            Element slits = (Element) doc.getElementsByTagName("Slits").item(0);
            if (slits != null && slits.hasAttribute("Quantity")) {
                return slits.getAttribute("Quantity");
            }
        } catch (Exception e) {
            System.err.println("Error getting Quantity: " + e.getMessage());
        }
        return "";
    }

    private String getMaterialReference(Document doc) {
        try {
            Element laserInfo = (Element) doc.getElementsByTagName("LaserInformation").item(0);
            if (laserInfo != null && laserInfo.hasAttribute("MaterialReference")) {
                return laserInfo.getAttribute("MaterialReference");
            }
        } catch (Exception e) {
            System.err.println("Error getting MaterialReference: " + e.getMessage());
        }
        return "";
    }

    private String getLaserFile(Document doc) {
        try {
            Element laserInfo = (Element) doc.getElementsByTagName("LaserInformation").item(0);
            if (laserInfo != null && laserInfo.hasAttribute("LaserFile")) {
                return laserInfo.getAttribute("LaserFile");
            }
        } catch (Exception e) {
            System.err.println("Error getting LaserFile: " + e.getMessage());
        }
        return "";
    }

    private void showAlert(String title, String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION
        );
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // faila kopēšana uz lāzeri
    private void sendToABG(/*String fileName, String jobID, String material, String numberPerRoll*/) {
        Path source = Paths.get(AbgXmlFolder + "/" + xmlList.getSelectionModel().getSelectedItem());
        Path target = Paths.get(DESTINATION_FOLDER + "/" + xmlList.getSelectionModel().getSelectedItem());

        xmlList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("File copied successfully.");
        } catch (IOException e) {
            e.printStackTrace();
        }
        showAlert("Success", "Fails " + xmlList.getSelectionModel().getSelectedItem() + " nosūtīts");
    }

    // kopēt PDF uz lāzeri
    private void sendPdfToABG() {
        Path source = Paths.get(PDF_FOLDER + "/" + pdfListFX.getSelectionModel().getSelectedItem());
        Path target = Paths.get(PDF_DESTINATION_FOLDER + "/" + pdfListFX.getSelectionModel().getSelectedItem());

        pdfListFX.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("File copied successfully.");
        } catch (IOException e) {
            e.printStackTrace();
        }
        showAlert("Success", "Fails " + pdfListFX.getSelectionModel().getSelectedItem() + " nosūtīts");
    }

    private void clearFields(){
        jobIDFX.setText("");
        stepCountFX.setText("");
        windingTypeFX.setText("");
        runLengthFX.setText("");
        innerCoreDiameterFX.setText("");
        labelRepeatFX.setText("");
        backScoreWidthFX.setText("");
        slitsQuantityFX.setText("");
        materialFX.setText("");
        matChoiceFX.setValue("");
        laserFileFX.setText("");
    }

    private void showPdfPreview(String fileName) {
        try {
            File file = new File(PDF_FOLDER + File.separator + fileName);

            try (PDDocument document = PDDocument.load(file)) {

                PDFRenderer renderer = new PDFRenderer(document);

                BufferedImage image = renderer.renderImageWithDPI(0, 150);

                Image fxImage = SwingFXUtils.toFXImage(image, null);

                pdfPreviewFX.setImage(fxImage);
            }


        } catch (Exception e) {
            e.printStackTrace();
            statusFX.setText("Failed to preview PDF");
        }
    }
}