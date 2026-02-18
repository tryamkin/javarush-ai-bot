package com.javarush.halloween;

import io.github.cdimascio.dotenv.Dotenv;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class HalloweenBoltApp extends SimpleTelegramBot {

    public HalloweenBoltApp(String token) {
        super(token);
    }

    private AIService aiService = new AIService();
    private AppMode mode;
    private String imageType = "create_anime";
    private ArrayList<Path> imageList = new ArrayList<>();

    //TODO: основний функціонал бота писатимемо тут

    public void startCommand(){
        mode = AppMode.MAIN;
        String currentChatId = getCurrentChatId();
        createUserDir(currentChatId);

        hideMainMenu();

        showMainMenu("/start", "🧟‍♂️ Головне меню бота",
                "/image", "⚰️ Створюємо зображення",
                "/edit", "🧙‍♂️ Змінюємо зображення",
                "/merge", "🕷️ Об'єднуємо зображення",
                "/party", "🎃 Фото для Halloween-вечірки",
                "/video", "🎬☠️ Моторошне Halloween-відео з фото");


        String mainText =  loadMessage("main");
        sendPhotoMessage("main");
        sendTextMessage(mainText);

    }

    public void imageCommand (){
       mode = AppMode.CREATE;
       sendPhotoMessage("create");
       String createText = loadMessage("create");
       sendTextButtonsCheckMessage(createText, imageType,
               "create_anime","👧 Аніме",
               "create_photo","📸 Фото");

    }

    public void imageMessage (){
        String text = getMessageText();
        String chatId = getCurrentChatId();
        Path photoPath = Path.of("users/"+chatId+"/photo.jpg");
        String promt = loadPrompt(imageType);
        aiService.createImage(promt + text, photoPath);
        sendPhotoMessage(photoPath);
    }

    public void editCommand (){
        mode = AppMode.EDIT;
        String text = loadMessage("edit");
        sendPhotoMessage("edit");
        sendTextMessage(text);

    }

    public void editMessage (){
        String text = getMessageText();
        String chatId = getCurrentChatId();
        Path photoPath = Path.of("users/" + chatId + "/photo.jpg");
        if(!Files.exists(root.resolve(photoPath))){
            sendTextMessage("Спочатку завантажте зображення");
            return;
        }
        String prompt = loadPrompt("edit");
        aiService.editImage(photoPath, prompt + text, photoPath);
        sendPhotoMessage(photoPath);
    }

    public void savePhoto(){
        var photolast = getMessagePhotoList().getLast();
        var fileId = photolast.getFileId();
        String userId = getCurrentChatId();
        Path photoPath = Path.of("users/" + userId + "/photo.jpg");
        downloadTelegramFile(fileId, photoPath);
        sendTextMessage("Фото готова для роботи");

    }

    public void mergeCommand(){
        mode = AppMode.MERGE;
        imageList.clear();
        String text = loadMessage("merge");
        sendPhotoMessage("merge");
        sendTextButtonsMessage(text,
                "merge_join","Просто об’єднати зображення",
                "merge_first","Додати всіх на перше зображення",
                "merge_last","Додати всіх на останнє зображення");
    }


    public void mergeAddPhoto (){
        var photo = getMessagePhotoList().getLast();
        var fileId = photo.getFileId();
        int count = imageList.size() + 1;
        String userId = getCurrentChatId();
        Path photoPath = Path.of("users/" + userId + "/photo"+count+".jpg");
        downloadTelegramFile(fileId, photoPath);
        imageList.add(photoPath);
        sendTextMessage(count + " Фото готово для роботи");


    }

    public void onPhoto (){
        if (mode == AppMode.MERGE){
            mergeAddPhoto();
        } else {
            savePhoto();
        }
    }

    public void mergeButtonCallback (){
        if(imageList.size() < 2){
            sendTextMessage("Спочатку завантажте 2 фото");
            return;
        }
        String userId = getCurrentChatId();
        Path photoPath = Path.of("users/" + userId + "/result.jpg");
        String buttonKey = getButtonKey();
        String prompt = loadPrompt(buttonKey);
        sendTextMessage("Поїхали");
        aiService.mergeImages(imageList,prompt, photoPath);
        sendPhotoMessage(photoPath);
    }

    public void partyCommand (){
        mode = AppMode.PARTY;
           String text = loadMessage("party");
           sendPhotoMessage("party");
           sendTextButtonsMessage(text,
                   "party_image1", "🐺 Місячне затемнення (перевертень)",
                   "party_image2", "🦇 Прокляте дзеркало (вампір)",
                   "party_image3", "🔮 Відьмине коло (дим і руни)",
                   "party_image4", "🧟 Гниття часу (зомбі)",
                   "party_image5", "😈 Призов демона (демон)"
                   );
    }

    public void videoCommand(){
        mode = AppMode.VIDEO;
        String text = loadMessage("video");
        sendPhotoMessage("video");
        sendTextButtonsMessage(text,
                "video1", "🌕 Місячне затемнення (перевертень)",
                "video2", "🩸 Прокляте дзеркало (вампір)",
                "video3", "🧙‍♀️ Відьмине коло (дим і руни)",
                "video4", "🧟 Гниття часу (зомбі)",
                "video5", "😈 Пентаграма призову (демон)"
                );

    }

    public void onMessage(){
        if (mode == AppMode.CREATE){
            imageMessage();
        }else if (mode == AppMode.EDIT){
           editMessage();
        }
        else {
            String userInputMessage = getMessageText();
            sendTextMessage("*Привіт*!");
            sendTextMessage("Ти написав   " + userInputMessage);
        }
    }

    public void imageButtonCallback(){
        imageType = getButtonKey();
        String text = loadMessage("create");
        Message buttonMessage = getButtonMessage();
        updateMessage(buttonMessage,text,imageType,
                "create_anime","👧 Аніме",
                           "create_photo","📸 Фото");
    }


    public void partyButtonCallback (){
        String chatId = getCurrentChatId();
        Path photoPath = Path.of("users/" + chatId + "/photo.jpg");
        Path resultPath = Path.of("users/" + chatId + "/result.jpg");
        if(!Files.exists(root.resolve(photoPath))){
            sendTextMessage("Спочатку завантажте зображення");
            return;
        }
        String buttonKey = getButtonKey();
        String prompt = loadPrompt(buttonKey);
        aiService.editImage(photoPath,prompt,resultPath);
        sendPhotoMessage(resultPath);
    }

    public void videoButtonCallback (){
        String chatId = getCurrentChatId();
        Path photoPath = Path.of("users/" + chatId + "/photo.jpg");
        Path resultPathVideo = Path.of("users/" + chatId + "/video.mp4");
        if(!Files.exists(root.resolve(photoPath))){
            sendTextMessage("Спочатку завантажте зображення");
            return;
        }
        String buttonKey = getButtonKey();
        String prompt = loadPrompt(buttonKey);
        sendTextMessage("Генерація відео займе близько 20 секунд");
        aiService.videoFromTextAndImage(photoPath,prompt,resultPathVideo);
        sendVideoMessage(resultPathVideo);

    }

    @Override
    public void onInitialize() {
        addMessageTextHandler(this::onMessage);
        addMessagePhotoHandler(this::onPhoto);
        //addButtonHandler("^.*",this::helloButtonCallback);
        addButtonHandler("^create_.*", this::imageButtonCallback);
        addButtonHandler("^merge_.*", this::mergeButtonCallback);
        addButtonHandler("^party.*", this::partyButtonCallback);
        addButtonHandler("^video.*", this::videoButtonCallback);
        addCommandHandler("party", this::partyCommand);
        addCommandHandler("start",this::startCommand);
        addCommandHandler("image",this::imageCommand);
        addCommandHandler("edit",this::editCommand);
        addCommandHandler("merge",this::mergeCommand);
        addCommandHandler("video",this::videoCommand);

        //TODO: і ще трохи тут
    }
    enum AppMode {
        MAIN,
        CREATE,
        EDIT,
        MERGE,
        PARTY,
        VIDEO
    }

    // Створюємо Telegram-бота
    public static void main(String[] args) throws TelegramApiException {
        Dotenv env = Dotenv.configure().ignoreIfMissing().load();
        String telegramToken = env.get("TELEGRAM_TOKEN");

        var botsApplication = new TelegramBotsLongPollingApplication();
        botsApplication.registerBot(telegramToken, new HalloweenBoltApp(telegramToken));
    }
}