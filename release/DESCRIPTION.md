# MCA Origins Compat

**MCA Origins Compat** bridges **Minecraft Comes Alive (MCA Reborn)** and **Origins** for Fabric 1.21.1!  
Now, when you have children in MCA Reborn (with a villager or another player), your **Origin race** and each of its **individual advantages and disadvantages** can be genetically passed down to your children!

---

## Tested Environment
`mca-origins-compat-1.0.1+1.21.1.jar` has been tested with:
- **Minecraft:** `1.21.1`
- **Fabric Loader:** `0.20.1`
- **Origins:** `Origins-1.13.0-pre.4+mc.1.21.1`
- **MCA Reborn:** Both `mca-fabric-7.7.36-beta.3+1.21.1` **and** `mca-fabric-7.8.1-1.21.1` (`7.7.x` & `7.8.x` dual compatibility!)

---

## Key Features

### Dual-Layer Probabilistic Inheritance (Default 50% / 50%)
- **Race Inheritance Chance (Default: 50%):** When a child is born, they have a configurable chance to inherit their parent's Origin race (otherwise they are born Human).
- **Per-Power Inheritance Chance (Default: 50%):** Even when a child inherits your Origin, **every single power, advantage, and disadvantage** is rolled independently! For example, an Enderian child might inherit Teleportation and Tall Stature (~3 blocks tall), while NOT inheriting Hydrophobia or Scared of Gourds — making every child truly unique!
- **Multi-Generation & Hybrid Support:** Supports passing Origins down to grandchildren (villager + villager children) and includes a configurable **Hybrid Mode** when two players with different Origins have a child together.
- **Custom Origins Compatible:** Dynamically reads powers from any Origins datapack or addon!
- **Optional Enderian Tall Stature Trait:** Adds an inheritable ~3-block tall stature power (`mca_origins:enderian_tall_stature`) for Enderian children (toggleable in config).

### Autonomous NPC Origin AI & Body Visual Effects
- **Enderman-Style Teleport AI:** Enderian children who inherit Teleportation autonomously throw Enderian pearls outdoors or blink indoors — teleporting around naturally, taking shortcuts toward destinations, catching up when following you, and escaping water or hostile mobs (while respecting MCA's *Stay* command).
- **Other Origin Behaviors:** Supports Elytrian air launches & safe gliding, Phantomize toggling, Avian egg laying on waking up, Arachnid wall climbing, and Merling water-seeking.
- **Body Particle Effects:** Children display authentic visual effects matching their inherited Origin and powers — such as pink/purple Enderman portal shimmer, Blazeborn flames, Merling bubbles, Phantom wisps, and water-vulnerability steam!

### In-Game Inspection, Destiny Spawn Harmony & Full Configurability
- **MCA Destiny + Origins Spawn Harmony:** Automatically waits until you finish selecting your Origin before opening MCA's character customization screen, and skips MCA spawn-location teleportation so Origins always controls your starting dimension & spawn point (e.g., Blazeborn properly spawns in the Nether; toggleable in config).
- **Villager Interact Screen Panel:** Right-click any grown child to immediately view their **Origin & Powers Card** in the bottom-left corner, clearly showing every inherited power (`✔`) and non-inherited power (`✘`).
- **Baby Item Tooltip:** Hover over an MCA baby item (and hold `Shift`) to preview its Origin and rolled powers.
- **In-Game Settings (Mod Menu + Cloth Config) & JSON Config:** Adjust all chances (`0%–100%`), teleport intervals, visual effects, hybrid mode, and safety toggles directly from the **Mods** menu or `config/mca_origins.json`.
- **Admin/Test Commands:** `/mcaorigins inspect`, `/mcaorigins set`, `/mcaorigins reroll`, `/mcaorigins reload`.
- **Languages:** English & Turkish (`en_us`, `tr_tr`).

---

## Türkçe Açıklama

**MCA Origins Compat**, **Minecraft Comes Alive (MCA Reborn)** ile **Origins** modlarını Fabric 1.21.1 için bir araya getiren bir uyumluluk modudur!

### Test Edilen Sürümler
`mca-origins-compat-1.0.1+1.21.1.jar` dosyası aşağıdaki sürümlerle birlikte test edilmiştir:
- **Fabric Loader:** `0.20.1`
- **Origins:** `Origins-1.13.0-pre.4+mc.1.21.1`
- **MCA Reborn:** Hem `mca-fabric-7.7.36-beta.3+1.21.1` **hem de** `mca-fabric-7.8.1-1.21.1` (`7.7.x` ve `7.8.x` çift sürüm uyumlu!)

### Özellikler
- **%50 Irk + %50 Özellik Başına Kalıtım (Ayarlanabilir):** Çocuğunuz varsayılan %50 ihtimalle sizin Origin ırkınızı alır (%50 Human). Irkı alsa bile o ırkın **her bir avantajı ve dezavantajı ayrı ayrı %50 ihtimalle** çocuğa geçer (örneğin ışınlanabilen veya ışınlanamayan, uzun boylu veya normal boylu, sudan hasar alan veya almayan benzersiz Enderian çocuklar).
- **Enderman & Origin Yapay Zekası:** Işınlanma özelliği alan Enderian çocuklar Enderman gibi arada kendi kendine ışınlanır, inci atar, tehlikeden/sudan kaçar ve sizi takip ederken yetişmek için ışınlanır. Elytrian, Phantom, Avian, Arachnid ve Merling için de özel NPC davranışları bulunur.
- **Vücut Görsel Efektleri:** Enderian çocukların etrafında pembe/mor Enderman parıltısı, Blazeborn çocukların etrafında alevler ve diğer ırklara özel partikül efektleri görünür.
- **Özellik Görüntüleme Paneli:** Hem bebek eşyasının açıklamasında hem de büyüyen çocuğun MCA etkileşim ekranının sol alt köşesinde ırkı ve aldığı/almadığı tüm özellikleri görebilirsiniz.
- **Oyun İçi Ayarlar:** **Mods** sekmesinden (Mod Menu + Cloth Config) veya `config/mca_origins.json` dosyasından tüm olasılık ve davranışları dilediğiniz gibi değiştirebilirsiniz.
- **MCA Destiny + Origins Başlangıç Uyumu:** Oyun başında önce Origin seçimi tamamlanır, MCA karakter düzenleme ekranı çakışmadan açılır ve başlangıç boyutu/konumu her zaman Origins'in elinde kalır (ör. Blazeborn Nether'da doğar; ayarlardan açılıp kapatılabilir).
- **Çoklu Nesil & Melez Modu:** İki farklı Origin'e sahip oyuncu çocuk yaptığında Tek Ebeveyn veya Melez (iki ırkın özelliklerinden karışık) modu seçilebilir; torunlara aktarım da desteklenir.

*Created by **Elimin Ayarı Yok***
