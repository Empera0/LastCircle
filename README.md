# LastCircle

Takım tabanlı bir Minecraft battle royale eklentisi (Paper 1.21+). Dairesel bir arena pizza
dilimleri gibi renkli bölgelere ayrılır; her takımın kendi renk bloğu vardır. **Başka bir
takımın renk bloğuna basan oyuncu anında elenir.** Son hayatta kalan takım maçı kazanır.

## Özellikler

- **Renk-ölüm mekaniği** — global blok eşlemesi: takıma atanmış bloğa (örn. kırmızı beton)
  rakip bir oyuncu bastığında yıldırım efektiyle elenir.
- **Şematik tabanlı arena** — harita elle inşa edilip WorldEdit ile `.schem` olarak kaydedilir;
  eklenti maç başında/sonunda şemayı yapıştırarak arenayı sıfırlar (bozulan/eklenen bloklar temizlenir).
- **Loot varilleri** — belirlenen konumlarda periyodik olarak (varsayılan 60 sn) içi rastgele
  eşya dolu variller belirir; maç ilerledikçe daha nadir eşyalar çıkar (`loot.yml` ile 3 kademeli).
- **Dilim çökmesi** — bir takım tamamen elendiğinde renk blokları bedrock'a dönüşür ve dilim
  herkes için yürünebilir hale gelir.
- **Daralan world border** — arena başına ayarlanabilir merkez, başlangıç/bitiş çapı, gecikme ve süre.
- **Sidebar** — tüm takımlar kendi renkleriyle, canlı oyuncu sayısı ve maç süresi; saniyede bir güncellenir.
- **Maç akışı** — başlangıç geri sayımı (oyuncular sabitlenir), eleme/kazanma efektleri
  (yıldırım, havai fişek, title), maç sonunda herkes lobiye döner ve arena otomatik sıfırlanır.
- **Otomatik başlatma** — yeterli takım online olduğunda maç kendiliğinden başlar (varsayılan açık);
  sunucu bir ağın (hub/lobi) oyun sunucusu olarak sürekli döngüde çalışabilir.
- **Çoklu kit** — envanterden (zırh ve off-hand dahil) istenen sayıda isimli kit kaydedilir,
  aktif kit seçilir ve maç başında herkese verilir.
- **İstatistik altyapısı** — kill/galibiyet/maç olayları `StatsSink` arayüzünden akar; şimdilik
  konsola yazılır, ileride hub veritabanına yazan implementasyonla değiştirilecek şekilde tasarlandı.
- **11 dil desteği** — İngilizce (varsayılan), Türkçe, Çince, İspanyolca, Hintçe, Portekizce,
  Rusça, Japonca, Korece, Bengalce, Fransızca. Tüm oyuncu mesajları ve GUI metinleri
  `plugins/LastCircle/lang/` klasöründeki dosyalardan gelir; renkler MiniMessage etiketleriyle
  çeviri dosyasının içindedir.
- **Envanter GUI** — `/circle menu` ile tüm kurulum (arena, takım, varil, kit, lobi, maç)
  komut yazmadan yapılabilir; isim girişleri sohbet üzerinden alınır.
- **PvP ve bağlantı desteği** — PvP ölümleri elemeye sayılır; maç ortasında düşen oyuncu
  takımını kaybetmez, geri bağlanınca devam eder.

## Kurulum

1. [Paper](https://papermc.io) 1.21.x sunucusu kurun (Spigot desteklenmez — Adventure API gerekir).
2. [WorldEdit](https://enginehub.org/worldedit) 7.3+ eklentisini `plugins/` klasörüne koyun
   (FAWE da çalışır).
3. `lastcircle-*.jar` dosyasını `plugins/` klasörüne koyun ve sunucuyu başlatın.
4. Arena şemanızı `plugins/LastCircle/schematics/` klasörüne koyun.

## Hızlı başlangıç

```
/circle arena create klasik
/circle arena setschematic klasik harita.schem
/circle arena setorigin klasik here        (şemanın yapıştırılacağı noktada durun)
/circle arena paste klasik

/circle team create kirmizi Kırmızı Takım
/circle team setcolor kirmizi RED_CONCRETE
/circle team setspawn kirmizi              (kırmızı dilimin spawn noktasında durun)
  ... diğer takımlar için tekrarlayın ...

/circle barrel add                          (baktığınız bloğun üstüne ekler; x y z de verilebilir)
/circle lobby set                           (lobi noktasında durun)
/circle kit save baslangic                  (kit envanterinizdeyken çalıştırın)

/circle team join kirmizi
/circle start klasik
```

Veya hepsini GUI'den yapın: `/circle menu`

## Komutlar

| Komut | Açıklama | İzin |
|---|---|---|
| `/circle` veya `/circle menu` | Yapılandırma GUI'sini açar | `lastcircle.menu` |
| `/circle arena create/setschematic/setorigin/setborder/paste/reset` | Arena yönetimi | `lastcircle.command.arena` |
| `/circle team create/setcolor/setchatcolor/setspawn/colors` | Takım yönetimi | `lastcircle.command.team` |
| `/circle team join <takım> [oyuncu]` | Takıma katıl | `lastcircle.command.join` |
| `/circle barrel add [x y z]` / `remove <no>` | Varil konumları (koordinatsız: bakılan blok) | `lastcircle.command.barrel` |
| `/circle start [arena]` / `/circle stop` | Maç kontrolü | `lastcircle.command.match` |
| `/circle kit save/select/give/delete/list` | İsimli kitler; `select` aktif kiti belirler | `lastcircle.command.kit` |
| `/circle lobby set/tp` | Lobi konumu | `lastcircle.command.lobby` |
| `/circle reload` | YAML'ları yeniden yükle | `lastcircle.command.reload` |

Tüm izinlerin varsayılanı `op`'tur (`join` hariç — herkes kullanabilir).

## Yapılandırma

`plugins/LastCircle/config.yml`:

```yaml
language: en                   # dil: en, tr, zh, es, hi, pt, ru, ja, ko, bn, fr
countdown-seconds: 10          # maç başı geri sayım
barrel-interval-seconds: 60    # varil dalgası aralığı
items-per-barrel: 4            # varil başına eşya
post-match-delay-seconds: 10   # maç sonu -> lobiye dönüş gecikmesi
auto-start:
  enabled: false               # otomatik maç başlatma
  min-teams: 2                 # gereken online takım sayısı
  delay-seconds: 30            # geri sayım süresi
  arena: ""                    # boşsa tek arena kullanılır
```

Diğer dosyalar: `arenas.yml`, `teams.yml`, `barrels.yml`, `loot.yml`, `kit.yml` — hepsi
komut/GUI tarafından otomatik yazılır; elle düzenlenirse `/circle reload` yeterlidir.

`loot.yml` kademe örneği:

```yaml
tiers:
  - min-seconds: 0             # maçın başından itibaren
    items:
      - material: BREAD
        min-amount: 1
        max-amount: 3
        weight: 20             # ağırlık ne kadar yüksekse o kadar sık çıkar
  - min-seconds: 180           # 3. dakikadan itibaren bu kademe kullanılır
    items:
      - material: IRON_SWORD
        min-amount: 1
        max-amount: 1
        weight: 12
```

## Derleme

Java 21 ve Maven gerekir:

```
mvn clean package
```

Çıktı: `target/lastcircle-1.0-SNAPSHOT.jar`
