# Satranç — 2D / 3D Java Masaüstü Satranç Oyunu

Java Swing ve Java2D kullanılarak geliştirilmiş; yapay zeka rakibi (Alpha-Beta Minimax), 6 farklı özel tasarım teması, yumuşak hamle animasyonları ve gerçek `.stl` 3D model desteği sunan masaüstü satranç uygulamasıdır.

## Ekran Görüntüleri

### 2D Klasik Ceviz Görünümü
![2D Klasik Ceviz](docs/screenshots/board-2d-classic.png)

### 2D Osmanlı Satranç Takımı Teması
![2D Osmanlı Teması](docs/screenshots/board-2d-ottoman.png)

### 3D Perspektif Görünüm (STL Modeller)
![3D STL Görünümü](docs/screenshots/board-3d-stl.png)

## Özellikler

- **Oyun Modları:** Açılışta **Beyaz ile Oyna**, **Siyah ile Oyna** (yapay zekaya karşı) veya **İki Kişilik (Yerel)** mod seçimi.
- **Siyah Perspektifi:** Siyah taraf seçildiğinde tahta ve dış çerçeve koordinatları (`H–A`, `1–8`) otomatik olarak oyuncuya döner.
- **Yapay Zeka Rakibi (`ChessAI`):** Alpha-Beta budamalı Minimax (derinlik 3) + Quiescence (taş alma devam araması) ile çalışan ve arayüzü dondurmayan (`SwingWorker`) bilgisayar rakibi.
- **6 Özel Tahta ve Taş Teması:** Üst menüdeki **Temalar** bölümünden oyun ortasında bile anlık geçiş:
  1. Klasik Ceviz (Ahşap)
  2. Osmanlı Satranç Takımı
  3. Şövalye Satranç Takımı
  4. Elmas Satranç Takımı
  5. Örgüden Yapılma Takım
  6. Ağaç Oyma Takım
- **2D ↔ 3D Perspektif Görünüm:** **Görünüm** menüsünden 2D düz tahta ile `chess-set_stl-model_files/` içindeki gerçek `.stl` 3D taş modellerini Z-tamponlu ışıklandırmayla çizen 3D perspektif görünüm arasında anlık geçiş.
- **Yumuşak Animasyonlar:** Taş hareketleri, rok (Şah + Kale), geçersiz hamle geri dönüşü ve alınan taşların solma efekti `ease-in-out` eğrisiyle akıcı şekilde oynatılır.
- **Tam Satranç Kuralları:** Şah, Şah Mat, Pat, Rok (kısa ve uzun), Geçerken Alma (En Passant), Piyon Terfisi ve Yetersiz Materyal beraberliği.

## Kullanılan Teknolojiler ve Klasör Yapısı

- **Dil & Arayüz:** Java 17+, Java Swing, Java2D
- **3D Rendering:** Özel saf Java ikili `.stl` okuyucu ve Z-buffer rasterizer (`StlRenderer`)

```text
satranç/
├── chess-set_stl-model_files/   # 3D STL taş modelleri (pawn, rook, knight, bishop, queen, king)
├── docs/screenshots/            # README ekran görüntüleri
└── src/
    ├── Board/
    │   └── Board.java           # Oyun mantığı, 2D/3D çizim, animasyon ve AI koordinasyonu
    ├── Main/
    │   ├── Main.java            # Ana pencere, ahşap çerçeve ve menü çubuğu
    │   ├── ChessAI.java         # Alpha-Beta Minimax + Quiescence yapay zeka motoru
    │   ├── Move.java            # Hamle veri modeli
    │   └── input.java           # Tıkla-oyna ve sürükle-bırak fare kontrolleri
    ├── Models/
    │   └── pieces.png           # Klasik 2D taş sprite görseli
    └── Pieces/
        ├── Piece.java           # Temel taş sınıfı
        ├── PieceRenderer.java   # Temalara özel vektör ve 3D taş çizimi
        ├── StlRenderer.java     # STL 3D mesh yükleyici ve Z-buffer rasterizer
        └── King, Queen, Rook, Bishop, Knight, Pawn.java
```

## Kurulum ve Çalıştırma

### Gereksinimler
- **JDK 17** veya üzeri (`javac` ve `java` komutları `PATH` üzerinde olmalı)

### Derleme ve Başlatma

```bash
# 1. Depoyu klonlayın
git clone https://github.com/Y1lmazz1/chess.git
cd chess

# 2. Derleyin (Windows PowerShell / CMD / Bash)
mkdir -p out/production/chess
javac -encoding UTF-8 -d out/production/chess -sourcepath src src/Main/*.java src/Board/*.java src/Pieces/*.java

# 3. Kaynak görselleri derleme klasörüne kopyalayın (sprite için)
cp -r src/Models out/production/chess/

# 4. Başlatın
java -cp out/production/chess Main.Main
```

*(Windows PowerShell için `cp -r` yerine `Copy-Item -Recurse src\Models out\production\chess\` kullanabilirsiniz.)*

## Bilinen Sınırlılıklar

- Hamle geri alma (Undo) ve hamle geçmişi listesi henüz arayüze eklenmemiştir.
- Yapay zeka arama derinliği sabit (`3` + quiescence) olarak ayarlıdır; zorluk seviyesi seçimi bulunmamaktadır.
- 3D görünüm, donanımsal OpenGL yerine CPU tabanlı Z-buffer ön-render kullandığından yalnızca sabit kamera açısından perspektif sunar.
