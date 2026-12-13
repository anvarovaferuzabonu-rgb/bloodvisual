package dev.blood.visual.util;

import java.util.HashMap;
import java.util.Map;

/** Русский/английский интерфейс: названия функций, настроек и описания. */
public final class Lang {
    public static boolean ru = true;

    private static final Map<String, String> NAMES = new HashMap<>();
    private static final Map<String, String> DESC = new HashMap<>();

    private static void n(String en, String ru) { NAMES.put(en, ru); }
    private static void d(String module, String ru) { DESC.put(module, ru); }

    static {
        // вкладки и страницы
        n("Visuals", "Визуалы"); n("HUD", "Интерфейс"); n("Utilities", "Утилиты");
        n("Theme", "Тема"); n("Configs", "Конфиги"); n("About", "О моде");

        // модули
        n("Ambience", "Атмосфера"); n("China Hat", "Китайская шляпа"); n("Swing Animation", "Анимация удара");
        n("Hit Particles", "Частицы удара"); n("Jump Circles", "Круги прыжка"); n("Custom Hand", "Своя рука");
        n("Cosmetics", "Косметика"); n("Item Physics", "Физика предметов"); n("Animations", "Анимации");
        n("Watermark", "Ватермарк"); n("Target HUD", "Цель"); n("Coordinates", "Координаты");
        n("Armor HUD", "Броня"); n("Inventory HUD", "Инвентарь"); n("Better Near", "Кто рядом");
        n("Full Bright", "Яркость"); n("Custom FOV", "Свой FOV"); n("Aspect Ratio", "Соотношение сторон");
        n("No Bad Effects", "Без плохих эффектов"); n("Auto Sprint", "Авто-спринт"); n("Fast EXP", "Быстрый опыт");
        n("Auto Command", "Авто-команда"); n("Custom Sounds", "Звуки ударов"); n("Main Menu", "Главное меню");

        d("Ambience", "Небо, погода и настроение: осень, зима, сияние, сакура, кровавая луна. Цвет неба настраивается.");
        d("China Hat", "Неоновый конус над головой (вид от третьего лица).");
        d("Swing Animation", "Разные анимации взмаха: боком, 360°, сверху, укол, кувырок.");
        d("Hit Particles", "Светящиеся искры при ударе по цели.");
        d("Jump Circles", "Неоновые кольца под ногами при прыжке.");
        d("Custom Hand", "Положение, размер и поворот руки/предмета от первого лица.");
        d("Cosmetics", "Нимб, рога, крылья, мечи за спиной, клинки вокруг. Видишь только ты.");
        d("Item Physics", "Выпавшие предметы лежат на земле и не крутятся (экспериментально).");
        d("Animations", "Эмоции на клавишу B: танцы, приветствие, сесть. Видишь только ты.");
        d("Watermark", "Плашка с названием, FPS, пингом и координатами.");
        d("Target HUD", "Карточка игрока, по которому бьёшь или целишься.");
        d("Coordinates", "XYZ, направление взгляда и координаты Незера.");
        d("Armor HUD", "Броня и её прочность прямо на экране.");
        d("Inventory HUD", "Содержимое инвентаря прямо на экране.");
        d("Better Near", "Список игроков рядом с дистанцией (10–80 блоков).");
        d("Full Bright", "Максимальная яркость, темноты нет.");
        d("Custom FOV", "Угол обзора больше стандартного предела 110.");
        d("Aspect Ratio", "Растягивает картинку: 4:3, 21:9 и свои значения.");
        d("No Bad Effects", "Локально скрывает слепоту, тьму и тошноту.");
        d("Auto Sprint", "Бежишь сам, пока идёшь вперёд.");
        d("Fast EXP", "Бутылочки опыта кидаются без задержки.");
        d("Auto Command", "Отправляет команду при входе или по таймеру.");
        d("Custom Sounds", "Колокольчик, бульк и другие звуки при ударе и крите.");
        d("Main Menu", "Красное меню Blood Visual вместо ванильного.");

        // настройки
        n("Preset", "Пресет"); n("Lock time", "Фиксировать время"); n("Clear weather", "Ясная погода");
        n("Particles", "Частицы"); n("Color tint", "Цветовой тон"); n("Radius", "Радиус"); n("Height", "Высота");
        n("Opacity", "Прозрачность"); n("Rim glow", "Свечение края"); n("Client color", "Цвет клиента");
        n("Hue", "Оттенок"); n("Mode", "Режим"); n("Strength", "Сила"); n("Amount", "Количество");
        n("Size", "Размер"); n("Lifetime (ticks)", "Время жизни (тики)"); n("Speed", "Скорость");
        n("Duration (ticks)", "Длительность (тики)"); n("Ring thickness", "Толщина кольца");
        n("Inner radius", "Внутренний радиус"); n("Offset X", "Сдвиг X"); n("Offset Y", "Сдвиг Y");
        n("Offset Z", "Сдвиг Z"); n("Scale", "Размер"); n("Rotate X", "Поворот X"); n("Rotate Y", "Поворот Y");
        n("Rotate Z", "Поворот Z"); n("Head", "Голова"); n("Back", "Спина"); n("Aura", "Аура");
        n("Lay flat", "Лежат плашмя"); n("Stop bobbing", "Без покачивания"); n("Auto third person", "Авто вид от 3-го лица");
        n("Stop on move", "Стоп при движении"); n("FPS", "FPS"); n("Ping", "Пинг"); n("Players only", "Только игроки");
        n("Show armor", "Показывать броню"); n("Hold time (s)", "Время показа (с)"); n("Show facing", "Направление");
        n("Nether coords", "Координаты Незера"); n("Decimals", "Десятичные"); n("Horizontal", "Горизонтально");
        n("Show percent", "Показывать %"); n("Show hotbar", "Показывать хотбар"); n("Range (blocks)", "Дистанция (блоки)");
        n("Max players", "Макс. игроков"); n("Show health", "Показывать HP"); n("Brightness", "Яркость");
        n("FOV", "FOV"); n("Ratio", "Соотношение"); n("Blindness", "Слепота"); n("Darkness", "Тьма");
        n("Nausea", "Тошнота"); n("Delay (ticks)", "Задержка (тики)"); n("Command", "Команда");
        n("Trigger", "Когда"); n("Delay (s)", "Задержка (с)"); n("Interval (s)", "Интервал (с)");
        n("Hit sound", "Звук удара"); n("Crit sound", "Звук крита"); n("Volume", "Громкость"); n("Pitch", "Тон");

        // значения режимов
        n("Golden Autumn", "Золотая осень"); n("Winter", "Зима"); n("Starry Night", "Звёздная ночь");
        n("Sunset", "Закат"); n("Blood Moon", "Кровавая луна"); n("Clear Day", "Ясный день");
        n("Smooth Arc", "Плавная дуга"); n("Side Slash", "Удар боком"); n("Spin 360", "Вращение 360");
        n("Overhead Chop", "Рубка сверху"); n("Stab", "Укол"); n("Flip", "Кувырок");
        n("None", "Нет"); n("Halo", "Нимб"); n("Horns", "Рога"); n("Crown", "Корона");
        n("Angel Wings", "Крылья ангела"); n("Demon Wings", "Крылья демона"); n("Katana", "Катана");
        n("Greatsword", "Меч-великан"); n("Scythe", "Коса"); n("Orbiting Blades", "Клинки вокруг");
        n("Pulse Rings", "Кольца пульса"); n("Custom", "Своё");
        n("On join", "При входе"); n("Interval", "По таймеру");
        n("Off", "Выкл"); n("Bell", "Колокольчик"); n("Bubble", "Бульк"); n("Chime", "Звон"); n("Pling", "Плинг");
        n("XP Orb", "Шар опыта"); n("Glass", "Стекло"); n("Vanilla Crit", "Ванильный крит");
        n("Level Up", "Левел-ап"); n("Anvil", "Наковальня"); n("Trident", "Трезубец"); n("Beacon", "Маяк");
        n("Thunder", "Гром");

        // анимации (эмоции)
        n("Wave", "Приветствие"); n("Sit", "Сесть"); n("Kneel", "На колени"); n("Floss", "Флосс");
        n("Disco", "Диско"); n("Happy Jump", "Прыжки радости"); n("Spin", "Волчок"); n("Clap", "Хлопки");
        n("T-Pose", "Т-поза"); n("Stop", "Стоп"); n("Animations menu", "Меню анимаций");

        // GPS, друзья, аирдроп
        n("GPS", "GPS"); n("Friends", "Друзья"); n("Airdrop GPS", "GPS аирдропа");
        d("GPS", "Метки по координатам: команда .gps add, стрелка и луч в мире.");
        d("Friends", "Друзья: нельзя ударить, подсветка кольцом. Команда .friend add ник.");
        d("Airdrop GPS", "Ловит сообщение об аирдропе в чате и ставит на него GPS-метку.");
        n("Beam", "Луч"); n("Arrows", "Стрелки"); n("Max shown", "Макс. меток"); n("Remove on arrival", "Удалять по прибытии");
        n("Arrival radius", "Радиус прибытия"); n("Protect friends", "Защита друзей"); n("Middle click add", "Колёсико = друг");
        n("Highlight", "Подсветка кольцом"); n("Marker", "Метка над головой"); n("Color", "Цвет");
        n("Keywords", "Ключевые слова"); n("Notify", "Уведомление"); n("Sound", "Звук"); n("Expire (min)", "Убрать через (мин)");
        n("Gemini", "Gemini");
        n("Armor Notify", "Уведомление о броне"); d("Armor Notify", "Предупреждает, когда прочность брони ниже порога (по умолчанию 20%).");
        n("Effects HUD", "Эффекты"); d("Effects HUD", "Активные баффы и дебаффы с таймером. Двигай и меняй размер в чате.");
        n("Friend List", "Список друзей"); d("Friend List", "Друзья на сервере: в сети или нет, и дистанция, если рядом.");
        n("Elytra Swap", "Свап элитр"); d("Elytra Swap", "Меняет нагрудник и элитры по бинду: сам открывает инвентарь и кликает.");
        n("Click Pearl", "Бросок жемчуга"); d("Click Pearl", "Бросает эндер-жемчуг из хотбара по бинду и возвращает слот.");
        n("Threshold (%)", "Порог (%)"); n("Repeat (s)", "Повтор (с)"); n("Screen alert", "Плашка на экране");
        n("Chat message", "Сообщение в чат"); n("Hide beacon effects", "Скрыть эффекты маяка");
        n("Show offline", "Показывать «не в сети»"); n("Open inventory", "Открывать инвентарь");
        n("Close after", "Закрывать после"); n("Switch back", "Вернуть слот");
        n("Dab", "Дэб"); n("Salute", "Салют");
        n("Kill Effect", "Эффект убийства"); d("Kill Effect", "Эффект при смерти цели: разрыв на куски, душа, молния, кровавый взрыв.");
        n("Shatter", "Разрыв на куски"); n("Soul", "Душа"); n("Lightning", "Молния"); n("Blood Burst", "Кровавый взрыв");
        n("Only my kills", "Только мои убийства");
        n("Preset sky", "Небо пресета"); n("Custom sky", "Своё небо"); n("Sky hue", "Оттенок неба");
        n("Sky saturation", "Насыщенность неба"); n("Sky brightness", "Яркость неба"); n("Sky strength", "Сила цвета неба");
        n("Fog follows sky", "Туман как небо"); n("Cloud tint", "Цвет облаков");
        n("Northern Lights", "Северное сияние"); n("Cherry Blossom", "Цветение сакуры");
        n("Trigger words", "Слова-триггеры"); n("Send message too", "Отправлять и в чат");
        n("Green", "Зелёный"); n("Cyan", "Голубой"); n("Gold", "Золотой"); n("Client", "Клиентский");
    }

    public static String tr(String s) {
        if (!ru) return s;
        String r = NAMES.get(s);
        return r == null ? s : r;
    }

    public static String desc(String module, String en) {
        if (!ru) return en;
        String r = DESC.get(module);
        return r == null ? en : r;
    }
}
