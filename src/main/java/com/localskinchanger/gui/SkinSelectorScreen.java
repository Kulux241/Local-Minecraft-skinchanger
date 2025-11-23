package com.localskinchanger.gui;

import com.localskinchanger.SkinChangerClient;
import com.localskinchanger.util.SkinLoader;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawableHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class SkinSelectorScreen extends Screen {

    private final List<String> skinFiles = new ArrayList<>();
    private int selectedIndex = -1;
    private int scrollOffset = 0;
    private static final int ITEMS_PER_PAGE = 8;

    // Download feature
    private TextFieldWidget urlField;
    private TextFieldWidget nameField;
    private boolean showingDownloadUI = false;
    private boolean downloadAsSlim = false;
    private String downloadStatus = "";

    // Edit feature
    private boolean showingEditUI = false;
    private TextFieldWidget editNameField;
    private boolean editAsSlim = false;

    public SkinSelectorScreen() {
        super(Text.literal("Skin Changer"));
    }

    private void loadSkinFiles() {
        skinFiles.clear();

        if (this.client == null) {
            return;
        }

        File skinsFolder = new File(client.runDirectory, "skins");

        if (!skinsFolder.exists()) {
            skinsFolder.mkdirs();
        }

        if (skinsFolder.exists() && skinsFolder.isDirectory()) {
            File[] files = skinsFolder.listFiles((dir, name) ->
                    name.toLowerCase().endsWith(".png"));

            if (files != null) {
                for (File file : files) {
                    skinFiles.add(file.getName());
                }
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        loadSkinFiles();

        int centerX = this.width / 2;

        if (showingDownloadUI) {
            initDownloadUI(centerX);
        } else if (showingEditUI) {
            initEditUI(centerX);
        } else {
            initNormalMode(centerX);
        }
    }

    private void initNormalMode(int centerX) {
        int startY = 60;

        // Create button for each visible skin
        for (int i = 0; i < Math.min(ITEMS_PER_PAGE, skinFiles.size() - scrollOffset); i++) {
            final int skinIndex = i + scrollOffset;
            String skinName = skinFiles.get(skinIndex);

            boolean isSelected = skinIndex == selectedIndex;
            boolean isActive = skinName.equals(SkinChangerClient.currentSkinName);

            String displayName = skinName;
            if (displayName.length() > 35) {
                displayName = displayName.substring(0, 32) + "...";
            }

            String prefix = isActive ? "✔ " : (isSelected ? "→ " : "");

            this.addDrawableChild(new ButtonWidget(
                    centerX - 150, startY + i * 25, 300, 20,
                    Text.literal(prefix + displayName),
                    button -> {
                        selectedIndex = skinIndex;
                        this.clearAndInit();
                    }
            ));
        }

        // Scroll up button
        if (scrollOffset > 0) {
            this.addDrawableChild(new ButtonWidget(
                    centerX - 150, startY + ITEMS_PER_PAGE * 25 + 5, 145, 20,
                    Text.literal("▲ Scroll Up"),
                    button -> {
                        scrollOffset = Math.max(0, scrollOffset - 1);
                        this.clearAndInit();
                    }
            ));
        }

        // Scroll down button
        if (scrollOffset + ITEMS_PER_PAGE < skinFiles.size()) {
            this.addDrawableChild(new ButtonWidget(
                    centerX + 5, startY + ITEMS_PER_PAGE * 25 + 5, 145, 20,
                    Text.literal("▼ Scroll Down"),
                    button -> {
                        scrollOffset = Math.min(skinFiles.size() - ITEMS_PER_PAGE, scrollOffset + 1);
                        this.clearAndInit();
                    }
            ));
        }

        // Download button
        this.addDrawableChild(new ButtonWidget(
                centerX - 205, this.height - 55, 100, 20,
                Text.literal("+ Download Skin"),
                button -> toggleDownloadUI()
        ));

        // Edit button (only if selected)
        if (selectedIndex >= 0 && selectedIndex < skinFiles.size()) {
            this.addDrawableChild(new ButtonWidget(
                    centerX - 205, this.height - 30, 100, 20,
                    Text.literal("✏ Edit"),
                    button -> toggleEditUI()
            ));
        }

        // Apply button
        this.addDrawableChild(new ButtonWidget(
                centerX - 102, this.height - 55, 100, 20,
                Text.literal("Apply Skin"),
                button -> applySkin()
        ));

        // Reset button
        this.addDrawableChild(new ButtonWidget(
                centerX + 2, this.height - 55, 100, 20,
                Text.literal("Reset to Default"),
                button -> resetSkin()
        ));

        // Close button
        this.addDrawableChild(new ButtonWidget(
                centerX - 50, this.height - 30, 100, 20,
                Text.literal("Close"),
                button -> this.close()
        ));
    }

    private void initDownloadUI(int centerX) {
        // Back button
        this.addDrawableChild(new ButtonWidget(
                centerX - 150, 50, 60, 20,
                Text.literal("← Back"),
                button -> toggleDownloadUI()
        ));

        urlField = new TextFieldWidget(this.textRenderer, centerX - 150, 90, 300, 20, Text.literal("URL"));
        urlField.setMaxLength(500);
        urlField.setText("https://...");  // Use setText instead of setPlaceholder
        this.addSelectableChild(urlField);
        this.setInitialFocus(urlField);

        nameField = new TextFieldWidget(this.textRenderer, centerX - 150, 130, 300, 20, Text.literal("Name"));
        nameField.setMaxLength(100);
        nameField.setText("my_skin.png");  // Use setText instead of setPlaceholder
        this.addSelectableChild(nameField);

        // Toggle button
        this.addDrawableChild(new ButtonWidget(
                centerX - 150, 170, 140, 20,
                Text.literal(downloadAsSlim ? "Model: Slim ✔" : "Model: Wide"),
                button -> {
                    downloadAsSlim = !downloadAsSlim;
                    button.setMessage(Text.literal(downloadAsSlim ? "Model: Slim ✔" : "Model: Wide"));
                }
        ));

        this.addDrawableChild(new ButtonWidget(
                centerX + 10, 170, 140, 20,
                Text.literal("Download"),
                button -> downloadSkin()
        ));

        // Close button
        this.addDrawableChild(new ButtonWidget(
                centerX - 50, this.height - 30, 100, 20,
                Text.literal("Close"),
                button -> this.close()
        ));
    }

    private void initEditUI(int centerX) {
        if (selectedIndex < 0 || selectedIndex >= skinFiles.size()) {
            showingEditUI = false;
            this.clearAndInit();
            return;
        }

        // Back button
        this.addDrawableChild(new ButtonWidget(
                centerX - 150, 50, 60, 20,
                Text.literal("← Back"),
                button -> toggleEditUI()
        ));

        String currentName = skinFiles.get(selectedIndex);

        if (!showingEditUI) {
            editAsSlim = currentName.toLowerCase().contains("slim") || currentName.toLowerCase().contains("alex");
        }

        editNameField = new TextFieldWidget(this.textRenderer, centerX - 150, 90, 300, 20, Text.literal("Name"));
        editNameField.setMaxLength(100);
        editNameField.setText(currentName.replace(".png", ""));
        this.addSelectableChild(editNameField);
        this.setInitialFocus(editNameField);

        // Toggle button
        this.addDrawableChild(new ButtonWidget(
                centerX - 150, 130, 140, 20,
                Text.literal(editAsSlim ? "Model: Slim ✔" : "Model: Wide"),
                button -> {
                    editAsSlim = !editAsSlim;
                    button.setMessage(Text.literal(editAsSlim ? "Model: Slim ✔" : "Model: Wide"));
                }
        ));

        this.addDrawableChild(new ButtonWidget(
                centerX + 10, 130, 140, 20,
                Text.literal("Save Changes"),
                button -> saveEdit()
        ));

        this.addDrawableChild(new ButtonWidget(
                centerX - 50, 170, 100, 20,
                Text.literal("Delete Skin"),
                button -> deleteSkin()
        ));

        // Close button
        this.addDrawableChild(new ButtonWidget(
                centerX - 50, this.height - 30, 100, 20,
                Text.literal("Close"),
                button -> this.close()
        ));
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        this.renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);

        int centerX = this.width / 2;

        // Title
        DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                Text.literal("Skin Changer"),
                centerX, 15, 0xFFFFFF);

        if (showingDownloadUI) {
            DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                    Text.literal("Download Skin from URL"),
                    centerX, 35, 0xFFFFFF);

            this.textRenderer.draw(matrices, Text.literal("URL:"), centerX - 150, 78, 0xFFFFFF);
            if (urlField != null) urlField.render(matrices, mouseX, mouseY, delta);

            this.textRenderer.draw(matrices, Text.literal("Filename:"), centerX - 150, 118, 0xFFFFFF);
            if (nameField != null) nameField.render(matrices, mouseX, mouseY, delta);

            if (!downloadStatus.isEmpty()) {
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal(downloadStatus),
                        centerX, 210, 0xFFFFFF);
            }
        } else if (showingEditUI) {
            if (selectedIndex >= 0 && selectedIndex < skinFiles.size()) {
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal("Edit: " + skinFiles.get(selectedIndex)),
                        centerX, 35, 0xFFFFFF);

                this.textRenderer.draw(matrices, Text.literal("New name:"), centerX - 150, 78, 0xFFFFFF);
                if (editNameField != null) editNameField.render(matrices, mouseX, mouseY, delta);
            }
        } else {
            // Normal mode
            if (skinFiles.isEmpty()) {
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal("No skins found!"),
                        centerX, 35, 0xFF5555);
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal("Click 'Download Skin' to add skins"),
                        centerX, 47, 0xAAAAAA);
            } else {
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal("Available Skins (" + skinFiles.size() + " total) - Page " +
                                (scrollOffset / ITEMS_PER_PAGE + 1) + "/" +
                                ((skinFiles.size() - 1) / ITEMS_PER_PAGE + 1)),
                        centerX, 40, 0xAAAAAA);
            }

            // Show current active skin
            if (SkinChangerClient.currentSkinName != null) {
                DrawableHelper.drawCenteredText(matrices, this.textRenderer,
                        Text.literal("Active: " + SkinChangerClient.currentSkinName),
                        centerX, this.height - 70, 0x55FF55);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!showingDownloadUI && !showingEditUI && skinFiles.size() > ITEMS_PER_PAGE) {
            scrollOffset = Math.max(0, Math.min(skinFiles.size() - ITEMS_PER_PAGE,
                    scrollOffset - (int) amount));
            this.clearAndInit();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    private void toggleDownloadUI() {
        showingDownloadUI = !showingDownloadUI;
        showingEditUI = false;
        downloadStatus = "";
        downloadAsSlim = false;
        this.clearAndInit();
    }

    private void toggleEditUI() {
        if (showingEditUI) {
            showingEditUI = false;
            editAsSlim = false;
        } else {
            showingEditUI = true;
        }
        this.clearAndInit();
    }

    private void downloadSkin() {
        if (urlField == null || nameField == null) return;

        String url = urlField.getText().trim();
        String filename = nameField.getText().trim();

        if (url.isEmpty() || url.equals("https://...")) {
            downloadStatus = "Please enter a URL";
            return;
        }

        if (filename.isEmpty() || filename.equals("my_skin.png")) {
            filename = "downloaded_skin";
        }

        if (!filename.endsWith(".png")) {
            filename += ".png";
        }

        if (downloadAsSlim && !filename.toLowerCase().contains("slim")) {
            filename = filename.replace(".png", "_slim.png");
        }

        downloadStatus = "Downloading...";

        final String finalFilename = filename;
        new Thread(() -> {
            try {
                URL skinUrl = new URL(url);
                HttpURLConnection connection = (HttpURLConnection) skinUrl.openConnection();
                connection.setRequestProperty("User-Agent", "MinecraftSkinChanger");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                InputStream in = connection.getInputStream();
                File skinsFolder = new File(client.runDirectory, "skins");
                File outputFile = new File(skinsFolder, finalFilename);

                FileOutputStream out = new FileOutputStream(outputFile);
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }

                out.close();
                in.close();

                downloadStatus = "Downloaded: " + finalFilename;

                client.execute(() -> {
                    loadSkinFiles();
                    if (client.player != null) {
                        client.player.sendMessage(Text.literal("Downloaded: " + finalFilename), false);
                    }
                });

            } catch (Exception e) {
                downloadStatus = "Error: " + e.getMessage();
                e.printStackTrace();
            }
        }).start();
    }

    private void saveEdit() {
        if (selectedIndex < 0 || selectedIndex >= skinFiles.size() || editNameField == null) return;

        String oldName = skinFiles.get(selectedIndex);
        String newName = editNameField.getText().trim();

        if (newName.isEmpty()) return;
        if (!newName.endsWith(".png")) newName += ".png";

        String baseName = newName.replace(".png", "").replaceAll("_(slim|wide)", "");
        if (editAsSlim) {
            newName = baseName + "_slim.png";
        } else {
            newName = baseName + "_wide.png";
        }

        try {
            File skinsFolder = new File(client.runDirectory, "skins");
            File oldFile = new File(skinsFolder, oldName);
            File newFile = new File(skinsFolder, newName);

            Files.move(oldFile.toPath(), newFile.toPath());

            if (client.player != null) {
                client.player.sendMessage(Text.literal("Renamed to: " + newName), false);
            }

            loadSkinFiles();
            selectedIndex = skinFiles.indexOf(newName);
            showingEditUI = false;
            this.clearAndInit();

        } catch (Exception e) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("Error: " + e.getMessage()), false);
            }
        }
    }

    private void deleteSkin() {
        if (selectedIndex < 0 || selectedIndex >= skinFiles.size()) return;

        String skinName = skinFiles.get(selectedIndex);

        try {
            File skinsFolder = new File(client.runDirectory, "skins");
            File skinFile = new File(skinsFolder, skinName);

            if (skinFile.delete()) {
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("Deleted: " + skinName), false);
                }

                loadSkinFiles();
                selectedIndex = -1;
                showingEditUI = false;
                this.clearAndInit();
            }

        } catch (Exception e) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("Error: " + e.getMessage()), false);
            }
        }
    }

    private void applySkin() {
        if (selectedIndex >= 0 && selectedIndex < skinFiles.size()) {
            String selectedSkin = skinFiles.get(selectedIndex);
            Identifier skinId = SkinLoader.loadSkinTexture(selectedSkin, "active");

            if (skinId != null) {
                SkinChangerClient.customSkinIdentifier = skinId;
                SkinChangerClient.currentSkinName = selectedSkin;
                SkinChangerClient.customSkinModel = SkinLoader.getSkinModel(selectedSkin);

                if (client.player != null) {
                    String modelType = SkinChangerClient.customSkinModel.equals("slim") ? "Slim" : "Wide";
                    client.player.sendMessage(Text.literal("Applied: " + selectedSkin + " (" + modelType + ")"), false);
                }
            }
        }
    }

    private void resetSkin() {
        SkinChangerClient.resetSkin();
        selectedIndex = -1;

        if (client.player != null) {
            client.player.sendMessage(Text.literal("Reset to default skin"), false);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}