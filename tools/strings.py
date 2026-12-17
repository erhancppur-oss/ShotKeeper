# Generates app/src/main/res/values*/strings.xml from one table.
# Run: python tools/strings.py   (from the project root)
# Keys must be the same in every language; the script fails if one is missing.
import os
import sys
from xml.sax.saxutils import escape

KEYS = [
    "tab_library", "tab_cleanup", "tab_bin", "tab_settings", "search_hint",
    "cat_all", "cat_finance", "cat_codes", "cat_notes", "cat_shopping", "cat_other", "cat_unsorted",
    "empty_library", "no_results", "indexing", "limited_access", "allow_all",
    "perm_title", "perm_body", "perm_grant", "perm_settings",
    "cleanup_hint", "cleanup_left", "cleanup_done",
    "action_keep", "action_delete", "action_later", "action_undo",
    "bin_desc", "bin_empty", "bin_delete_all", "bin_restore", "deleted_done",
    "timer_title", "timer_1d", "timer_7d", "timer_30d", "timer_forever",
    "days_badge", "expires_in", "kept_forever",
    "notif_new_title", "notif_new_title_many", "notif_new_body",
    "notif_expired_title", "notif_expired_body", "channel_new", "channel_expired",
    "settings_language", "language_system", "settings_notify", "settings_notify_desc",
    "settings_trash", "settings_trash_desc", "settings_manage_media", "settings_manage_media_desc",
    "settings_rescan", "settings_privacy", "copy_text", "text_copied", "no_text", "close", "ad_privacy",
]

T = {}

T["en"] = [
    "Library", "Clean up", "To delete", "Settings", "Search text in screenshots",
    "All", "Finance", "Codes & tickets", "Recipes & notes", "Shopping", "Other", "Reading…",
    "No screenshots yet. New ones will show up here automatically.", "Nothing found",
    "Reading text… %1$d left",
    "You shared only some photos. Allow all to organize every screenshot.", "Allow all",
    "Your screenshots, organized",
    "ShotKeeper reads the text in your screenshots on your phone, sorts them and clears the temporary ones when you say so. The text it reads never leaves your device.",
    "Allow access", "Open settings",
    "Right: keep · Left: delete · Up: delete in 7 days", "%1$d screenshots to review", "All caught up!",
    "Keep", "Delete", "7 days", "Undo",
    "Expired screenshots and the ones you marked. Nothing is deleted until you confirm.",
    "Nothing to delete", "Delete %1$d screenshots", "Keep", "%1$d screenshots deleted",
    "Keep for", "1 day", "7 days", "30 days", "Forever",
    "%1$dd", "Deletes in %1$d days", "Kept forever",
    "Screenshot saved · %1$s", "%1$d new screenshots", "Kept forever unless you pick a timer.",
    "Screenshots expired", "%1$d screenshots are ready to delete. Tap to review.",
    "New screenshots", "Expired screenshots",
    "Language", "Phone language", "Ask on new screenshots", "A small notification with 1, 7 and 30 day timers",
    "Move to trash first", "Deleted screenshots stay recoverable for 30 days",
    "Skip delete confirmations", "Media management access: Android deletes without asking each time",
    "Read all screenshots again", "Screenshots and their text stay on your phone. The internet is used only to show ads.",
    "Copy text", "Text copied", "No text found", "Close", "Ad privacy choices",
]

T["tr"] = [
    "Kitaplık", "Temizle", "Silinecekler", "Ayarlar", "Ekran görüntülerinde metin ara",
    "Tümü", "Finans", "Kod ve Bilet", "Tarif ve Not", "Alışveriş", "Diğer", "Okunuyor…",
    "Henüz ekran görüntüsü yok. Yenileri burada kendiliğinden görünecek.", "Sonuç yok",
    "Metin okunuyor… %1$d kaldı",
    "Yalnızca bazı fotoğrafları paylaştın. Tüm ekran görüntülerini düzenlemek için hepsine izin ver.", "Tümüne izin ver",
    "Ekran görüntülerin artık düzenli",
    "ShotKeeper ekran görüntülerindeki metni telefonunda okur, sınıflandırır ve geçici olanları sen söyleyince temizler. Okunan metinler asla cihazından çıkmaz.",
    "Erişime izin ver", "Ayarları aç",
    "Sağa: sakla · Sola: sil · Yukarı: 7 gün sonra sil", "İncelenecek %1$d ekran görüntüsü", "Hepsi tamam!",
    "Sakla", "Sil", "7 gün", "Geri al",
    "Süresi dolanlar ve silmek için işaretlediklerin. Sen onaylamadan hiçbir şey silinmez.",
    "Silinecek bir şey yok", "%1$d ekran görüntüsünü sil", "Sakla", "%1$d ekran görüntüsü silindi",
    "Saklama süresi", "1 gün", "7 gün", "30 gün", "Kalıcı",
    "%1$dg", "%1$d gün sonra silinecek", "Kalıcı olarak saklanıyor",
    "Ekran görüntüsü kaydedildi · %1$s", "%1$d yeni ekran görüntüsü", "Süre seçmezsen kalıcı olarak saklanır.",
    "Süresi dolan ekran görüntüleri", "%1$d ekran görüntüsü silinmeye hazır. İncelemek için dokun.",
    "Yeni ekran görüntüleri", "Süresi dolanlar",
    "Dil", "Telefonun dili", "Yeni ekran görüntüsünde sor", "1, 7 ve 30 gün seçenekli küçük bir bildirim",
    "Önce çöp kutusuna taşı", "Silinenler 30 gün boyunca geri alınabilir",
    "Silme onayını atla", "Medya yönetimi erişimi: Android her seferinde sormadan siler",
    "Tüm ekran görüntülerini yeniden oku", "Ekran görüntüleri ve metinleri telefonunda kalır. İnternet yalnızca reklam göstermek için kullanılır.",
    "Metni kopyala", "Metin kopyalandı", "Metin bulunamadı", "Kapat", "Reklam gizlilik seçenekleri",
]

T["de"] = [
    "Mediathek", "Aufräumen", "Zum Löschen", "Einstellungen", "Text in Screenshots suchen",
    "Alle", "Finanzen", "Codes & Tickets", "Rezepte & Notizen", "Shopping", "Sonstiges", "Wird gelesen…",
    "Noch keine Screenshots. Neue erscheinen hier automatisch.", "Nichts gefunden",
    "Text wird gelesen… noch %1$d",
    "Du hast nur einige Fotos freigegeben. Erlaube alle, um jeden Screenshot zu ordnen.", "Alle erlauben",
    "Deine Screenshots, geordnet",
    "ShotKeeper liest den Text deiner Screenshots direkt auf dem Handy, sortiert sie und räumt die temporären auf, wenn du es willst. Der gelesene Text verlässt nie dein Gerät.",
    "Zugriff erlauben", "Einstellungen öffnen",
    "Rechts: behalten · Links: löschen · Hoch: in 7 Tagen löschen", "%1$d Screenshots zu prüfen", "Alles erledigt!",
    "Behalten", "Löschen", "7 Tage", "Rückgängig",
    "Abgelaufene und markierte Screenshots. Gelöscht wird erst nach deiner Bestätigung.",
    "Nichts zu löschen", "%1$d Screenshots löschen", "Behalten", "%1$d Screenshots gelöscht",
    "Behalten für", "1 Tag", "7 Tage", "30 Tage", "Dauerhaft",
    "%1$d T", "Wird in %1$d Tagen gelöscht", "Dauerhaft behalten",
    "Screenshot gespeichert · %1$s", "%1$d neue Screenshots", "Bleibt dauerhaft, außer du wählst einen Timer.",
    "Screenshots abgelaufen", "%1$d Screenshots können gelöscht werden. Zum Prüfen tippen.",
    "Neue Screenshots", "Abgelaufene Screenshots",
    "Sprache", "Sprache des Telefons", "Bei neuen Screenshots fragen", "Kleine Benachrichtigung mit 1-, 7- und 30-Tage-Timer",
    "Zuerst in den Papierkorb", "Gelöschte Screenshots 30 Tage wiederherstellbar",
    "Löschbestätigung überspringen", "Zugriff auf Medienverwaltung: Android löscht ohne jedes Mal zu fragen",
    "Alle Screenshots neu lesen", "Screenshots und ihr Text bleiben auf deinem Handy. Das Internet wird nur für Werbung genutzt.",
    "Text kopieren", "Text kopiert", "Kein Text gefunden", "Schließen", "Datenschutz-Optionen für Werbung",
]

T["es"] = [
    "Biblioteca", "Limpiar", "Para borrar", "Ajustes", "Buscar texto en capturas",
    "Todo", "Finanzas", "Códigos y entradas", "Recetas y notas", "Compras", "Otros", "Leyendo…",
    "Aún no hay capturas. Las nuevas aparecerán aquí automáticamente.", "Sin resultados",
    "Leyendo texto… quedan %1$d",
    "Solo compartiste algunas fotos. Permite todas para organizar cada captura.", "Permitir todas",
    "Tus capturas, ordenadas",
    "ShotKeeper lee el texto de tus capturas en el teléfono, las clasifica y elimina las temporales cuando tú lo digas. El texto leído nunca sale de tu dispositivo.",
    "Permitir acceso", "Abrir ajustes",
    "Derecha: guardar · Izquierda: borrar · Arriba: borrar en 7 días", "%1$d capturas por revisar", "¡Todo al día!",
    "Guardar", "Borrar", "7 días", "Deshacer",
    "Capturas caducadas y las que marcaste. No se borra nada hasta que confirmes.",
    "Nada que borrar", "Borrar %1$d capturas", "Guardar", "%1$d capturas borradas",
    "Guardar durante", "1 día", "7 días", "30 días", "Siempre",
    "%1$d d", "Se borra en %1$d días", "Guardada para siempre",
    "Captura guardada · %1$s", "%1$d capturas nuevas", "Se guarda para siempre si no eliges un plazo.",
    "Capturas caducadas", "%1$d capturas listas para borrar. Toca para revisarlas.",
    "Capturas nuevas", "Capturas caducadas",
    "Idioma", "Idioma del teléfono", "Preguntar con capturas nuevas", "Una notificación pequeña con plazos de 1, 7 y 30 días",
    "Mover primero a la papelera", "Las capturas borradas se pueden recuperar durante 30 días",
    "Omitir confirmación de borrado", "Acceso de gestión multimedia: Android borra sin preguntar cada vez",
    "Volver a leer todas las capturas", "Las capturas y su texto se quedan en tu teléfono. Internet solo se usa para mostrar anuncios.",
    "Copiar texto", "Texto copiado", "No se encontró texto", "Cerrar", "Opciones de privacidad de anuncios",
]

T["fr"] = [
    "Bibliothèque", "Nettoyer", "À supprimer", "Paramètres", "Chercher du texte dans les captures",
    "Tout", "Finances", "Codes et billets", "Recettes et notes", "Shopping", "Autres", "Lecture…",
    "Aucune capture pour l’instant. Les nouvelles apparaîtront ici automatiquement.", "Aucun résultat",
    "Lecture du texte… encore %1$d",
    "Vous n’avez partagé que certaines photos. Autorisez tout pour ranger chaque capture.", "Tout autoriser",
    "Vos captures, bien rangées",
    "ShotKeeper lit le texte de vos captures sur le téléphone, les trie et efface les temporaires quand vous le décidez. Le texte lu ne quitte jamais votre appareil.",
    "Autoriser l’accès", "Ouvrir les paramètres",
    "Droite : garder · Gauche : supprimer · Haut : supprimer dans 7 jours", "%1$d captures à trier", "Tout est trié !",
    "Garder", "Supprimer", "7 jours", "Annuler",
    "Captures expirées et celles que vous avez marquées. Rien n’est supprimé sans votre accord.",
    "Rien à supprimer", "Supprimer %1$d captures", "Garder", "%1$d captures supprimées",
    "Garder pendant", "1 jour", "7 jours", "30 jours", "Toujours",
    "%1$d j", "Supprimée dans %1$d jours", "Gardée pour toujours",
    "Capture enregistrée · %1$s", "%1$d nouvelles captures", "Gardée pour toujours si vous ne choisissez pas de durée.",
    "Captures expirées", "%1$d captures sont prêtes à être supprimées. Touchez pour vérifier.",
    "Nouvelles captures", "Captures expirées",
    "Langue", "Langue du téléphone", "Demander pour chaque capture", "Une petite notification avec des durées de 1, 7 et 30 jours",
    "Mettre d’abord à la corbeille", "Les captures supprimées restent récupérables 30 jours",
    "Ignorer la confirmation", "Accès à la gestion des médias : Android supprime sans demander à chaque fois",
    "Relire toutes les captures", "Les captures et leur texte restent sur votre téléphone. Internet sert uniquement à afficher des annonces.",
    "Copier le texte", "Texte copié", "Aucun texte trouvé", "Fermer", "Choix de confidentialité des annonces",
]

T["it"] = [
    "Libreria", "Pulisci", "Da eliminare", "Impostazioni", "Cerca testo negli screenshot",
    "Tutti", "Finanza", "Codici e biglietti", "Ricette e note", "Shopping", "Altro", "Lettura…",
    "Ancora nessuno screenshot. I nuovi compariranno qui automaticamente.", "Nessun risultato",
    "Lettura del testo… ne mancano %1$d",
    "Hai condiviso solo alcune foto. Consenti tutto per ordinare ogni screenshot.", "Consenti tutto",
    "I tuoi screenshot, in ordine",
    "ShotKeeper legge il testo dei tuoi screenshot sul telefono, li ordina e cancella quelli temporanei quando lo decidi tu. Il testo letto non lascia mai il dispositivo.",
    "Consenti accesso", "Apri impostazioni",
    "Destra: tieni · Sinistra: elimina · Su: elimina tra 7 giorni", "%1$d screenshot da rivedere", "Tutto in ordine!",
    "Tieni", "Elimina", "7 giorni", "Annulla",
    "Screenshot scaduti e quelli che hai segnato. Non si elimina nulla senza la tua conferma.",
    "Niente da eliminare", "Elimina %1$d screenshot", "Tieni", "%1$d screenshot eliminati",
    "Tieni per", "1 giorno", "7 giorni", "30 giorni", "Per sempre",
    "%1$d g", "Eliminato tra %1$d giorni", "Tenuto per sempre",
    "Screenshot salvato · %1$s", "%1$d nuovi screenshot", "Resta per sempre se non scegli una durata.",
    "Screenshot scaduti", "%1$d screenshot pronti da eliminare. Tocca per rivederli.",
    "Nuovi screenshot", "Screenshot scaduti",
    "Lingua", "Lingua del telefono", "Chiedi per i nuovi screenshot", "Una piccola notifica con durate di 1, 7 e 30 giorni",
    "Sposta prima nel cestino", "Gli screenshot eliminati si possono recuperare per 30 giorni",
    "Salta la conferma di eliminazione", "Accesso alla gestione dei contenuti multimediali: Android elimina senza chiedere ogni volta",
    "Rileggi tutti gli screenshot", "Gli screenshot e il loro testo restano sul telefono. Internet serve solo a mostrare annunci.",
    "Copia testo", "Testo copiato", "Nessun testo trovato", "Chiudi", "Scelte sulla privacy degli annunci",
]

T["pt"] = [
    "Biblioteca", "Limpar", "Para apagar", "Configurações", "Buscar texto nas capturas",
    "Todas", "Finanças", "Códigos e ingressos", "Receitas e notas", "Compras", "Outros", "Lendo…",
    "Nenhuma captura ainda. As novas vão aparecer aqui automaticamente.", "Nada encontrado",
    "Lendo texto… faltam %1$d",
    "Você compartilhou só algumas fotos. Permita todas para organizar cada captura.", "Permitir todas",
    "Suas capturas, organizadas",
    "O ShotKeeper lê o texto das suas capturas no próprio celular, organiza tudo e apaga as temporárias quando você quiser. O texto lido nunca sai do seu aparelho.",
    "Permitir acesso", "Abrir configurações",
    "Direita: manter · Esquerda: apagar · Cima: apagar em 7 dias", "%1$d capturas para revisar", "Tudo em dia!",
    "Manter", "Apagar", "7 dias", "Desfazer",
    "Capturas vencidas e as que você marcou. Nada é apagado sem a sua confirmação.",
    "Nada para apagar", "Apagar %1$d capturas", "Manter", "%1$d capturas apagadas",
    "Manter por", "1 dia", "7 dias", "30 dias", "Para sempre",
    "%1$d d", "Será apagada em %1$d dias", "Mantida para sempre",
    "Captura salva · %1$s", "%1$d novas capturas", "Fica para sempre se você não escolher um prazo.",
    "Capturas vencidas", "%1$d capturas prontas para apagar. Toque para revisar.",
    "Novas capturas", "Capturas vencidas",
    "Idioma", "Idioma do celular", "Perguntar em novas capturas", "Uma notificação pequena com prazos de 1, 7 e 30 dias",
    "Mover para a lixeira primeiro", "As capturas apagadas podem ser recuperadas por 30 dias",
    "Pular confirmação de exclusão", "Acesso de gerenciamento de mídia: o Android apaga sem perguntar toda vez",
    "Ler todas as capturas de novo", "As capturas e o texto delas ficam no seu celular. A internet é usada só para mostrar anúncios.",
    "Copiar texto", "Texto copiado", "Nenhum texto encontrado", "Fechar", "Opções de privacidade de anúncios",
]

T["ru"] = [
    "Библиотека", "Очистка", "К удалению", "Настройки", "Поиск текста в скриншотах",
    "Все", "Финансы", "Коды и билеты", "Рецепты и заметки", "Покупки", "Другое", "Чтение…",
    "Скриншотов пока нет. Новые появятся здесь автоматически.", "Ничего не найдено",
    "Чтение текста… осталось %1$d",
    "Вы открыли доступ только к некоторым фото. Разрешите все, чтобы упорядочить каждый скриншот.", "Разрешить все",
    "Ваши скриншоты в порядке",
    "ShotKeeper читает текст скриншотов прямо на телефоне, сортирует их и удаляет временные, когда вы скажете. Распознанный текст никогда не покидает устройство.",
    "Разрешить доступ", "Открыть настройки",
    "Вправо: оставить · Влево: удалить · Вверх: удалить через 7 дней", "Осталось разобрать: %1$d", "Всё разобрано!",
    "Оставить", "Удалить", "7 дней", "Отменить",
    "Просроченные и отмеченные вами скриншоты. Ничего не удаляется без вашего подтверждения.",
    "Нечего удалять", "Удалить скриншоты: %1$d", "Оставить", "Удалено скриншотов: %1$d",
    "Хранить", "1 день", "7 дней", "30 дней", "Всегда",
    "%1$d д", "Удалится через %1$d дн.", "Хранится всегда",
    "Скриншот сохранён · %1$s", "Новых скриншотов: %1$d", "Хранится всегда, если не выбрать срок.",
    "Срок скриншотов истёк", "Готово к удалению: %1$d. Нажмите, чтобы проверить.",
    "Новые скриншоты", "Просроченные скриншоты",
    "Язык", "Язык телефона", "Спрашивать о новых скриншотах", "Небольшое уведомление со сроками 1, 7 и 30 дней",
    "Сначала в корзину", "Удалённые скриншоты можно восстановить в течение 30 дней",
    "Без подтверждения удаления", "Доступ к управлению медиафайлами: Android удаляет без вопросов",
    "Перечитать все скриншоты", "Скриншоты и их текст остаются на телефоне. Интернет используется только для показа рекламы.",
    "Копировать текст", "Текст скопирован", "Текст не найден", "Закрыть", "Настройки конфиденциальности рекламы",
]

T["ar"] = [
    "المكتبة", "تنظيف", "للحذف", "الإعدادات", "ابحث عن نص في لقطات الشاشة",
    "الكل", "مالية", "رموز وتذاكر", "وصفات وملاحظات", "تسوق", "أخرى", "جارٍ القراءة…",
    "لا توجد لقطات شاشة بعد. ستظهر الجديدة هنا تلقائيًا.", "لا توجد نتائج",
    "جارٍ قراءة النص… المتبقي %1$d",
    "شاركت بعض الصور فقط. اسمح بالكل لتنظيم كل لقطات الشاشة.", "السماح بالكل",
    "لقطات شاشتك منظمة",
    "يقرأ ShotKeeper النص في لقطات الشاشة على هاتفك، ويصنّفها، ويحذف المؤقتة منها عندما تقرر. لا يغادر النص المقروء جهازك أبدًا.",
    "السماح بالوصول", "فتح الإعدادات",
    "يمين: احتفاظ · يسار: حذف · أعلى: حذف بعد 7 أيام", "لقطات للمراجعة: %1$d", "تمت المراجعة كلها!",
    "احتفاظ", "حذف", "7 أيام", "تراجع",
    "لقطات انتهت مدتها وأخرى حددتها. لا يُحذف شيء قبل أن تؤكد.",
    "لا شيء للحذف", "حذف %1$d لقطة", "احتفاظ", "تم حذف %1$d لقطة",
    "الاحتفاظ لمدة", "يوم واحد", "7 أيام", "30 يومًا", "دائمًا",
    "%1$d ي", "ستُحذف بعد %1$d يوم", "محفوظة دائمًا",
    "تم حفظ لقطة الشاشة · %1$s", "لقطات جديدة: %1$d", "تبقى محفوظة دائمًا ما لم تختر مدة.",
    "انتهت مدة لقطات الشاشة", "%1$d لقطة جاهزة للحذف. اضغط للمراجعة.",
    "لقطات شاشة جديدة", "لقطات منتهية المدة",
    "اللغة", "لغة الهاتف", "السؤال عند كل لقطة جديدة", "إشعار صغير بمدد 1 و7 و30 يومًا",
    "النقل إلى المهملات أولًا", "يمكن استعادة اللقطات المحذوفة لمدة 30 يومًا",
    "تخطي تأكيد الحذف", "إذن إدارة الوسائط: يحذف Android دون السؤال في كل مرة",
    "إعادة قراءة كل اللقطات", "تبقى لقطات الشاشة ونصوصها على هاتفك. يُستخدم الإنترنت لعرض الإعلانات فقط.",
    "نسخ النص", "تم نسخ النص", "لم يُعثر على نص", "إغلاق", "خيارات خصوصية الإعلانات",
]

T["hi"] = [
    "लाइब्रेरी", "सफ़ाई", "हटाने के लिए", "सेटिंग", "स्क्रीनशॉट में टेक्स्ट खोजें",
    "सभी", "वित्त", "कोड और टिकट", "रेसिपी और नोट्स", "शॉपिंग", "अन्य", "पढ़ा जा रहा है…",
    "अभी कोई स्क्रीनशॉट नहीं। नए यहां अपने-आप दिखेंगे।", "कुछ नहीं मिला",
    "टेक्स्ट पढ़ा जा रहा है… %1$d बाकी",
    "आपने कुछ ही फ़ोटो साझा की हैं। हर स्क्रीनशॉट व्यवस्थित करने के लिए सभी की अनुमति दें।", "सभी की अनुमति दें",
    "आपके स्क्रीनशॉट, व्यवस्थित",
    "ShotKeeper आपके फ़ोन पर ही स्क्रीनशॉट का टेक्स्ट पढ़ता है, उन्हें छांटता है और आपके कहने पर अस्थायी स्क्रीनशॉट हटाता है। पढ़ा गया टेक्स्ट कभी आपके डिवाइस से बाहर नहीं जाता।",
    "अनुमति दें", "सेटिंग खोलें",
    "दाएं: रखें · बाएं: हटाएं · ऊपर: 7 दिन बाद हटाएं", "देखने के लिए %1$d स्क्रीनशॉट", "सब हो गया!",
    "रखें", "हटाएं", "7 दिन", "पहले जैसा करें",
    "समय पूरा हो चुके और आपके चुने स्क्रीनशॉट। आपकी पुष्टि के बिना कुछ नहीं हटता।",
    "हटाने को कुछ नहीं", "%1$d स्क्रीनशॉट हटाएं", "रखें", "%1$d स्क्रीनशॉट हटाए गए",
    "कितने समय रखें", "1 दिन", "7 दिन", "30 दिन", "हमेशा",
    "%1$d दिन", "%1$d दिन में हटेगा", "हमेशा के लिए रखा गया",
    "स्क्रीनशॉट सहेजा गया · %1$s", "%1$d नए स्क्रीनशॉट", "समय न चुनने पर हमेशा रखा जाएगा।",
    "स्क्रीनशॉट का समय पूरा", "%1$d स्क्रीनशॉट हटाने के लिए तैयार हैं। देखने के लिए टैप करें।",
    "नए स्क्रीनशॉट", "समय पूरा हुए स्क्रीनशॉट",
    "भाषा", "फ़ोन की भाषा", "नए स्क्रीनशॉट पर पूछें", "1, 7 और 30 दिन के विकल्प वाली छोटी सूचना",
    "पहले ट्रैश में भेजें", "हटाए गए स्क्रीनशॉट 30 दिन तक वापस लाए जा सकते हैं",
    "हटाने की पुष्टि छोड़ें", "मीडिया प्रबंधन अनुमति: Android हर बार पूछे बिना हटाता है",
    "सभी स्क्रीनशॉट दोबारा पढ़ें", "स्क्रीनशॉट और उनका टेक्स्ट आपके फ़ोन पर ही रहते हैं। इंटरनेट केवल विज्ञापन दिखाने के लिए इस्तेमाल होता है।",
    "टेक्स्ट कॉपी करें", "टेक्स्ट कॉपी हुआ", "कोई टेक्स्ट नहीं मिला", "बंद करें", "विज्ञापन गोपनीयता विकल्प",
]

T["in"] = [
    "Pustaka", "Bersihkan", "Akan dihapus", "Setelan", "Cari teks di tangkapan layar",
    "Semua", "Keuangan", "Kode & tiket", "Resep & catatan", "Belanja", "Lainnya", "Membaca…",
    "Belum ada tangkapan layar. Yang baru akan muncul di sini secara otomatis.", "Tidak ditemukan",
    "Membaca teks… sisa %1$d",
    "Anda hanya membagikan sebagian foto. Izinkan semua untuk merapikan setiap tangkapan layar.", "Izinkan semua",
    "Tangkapan layar Anda, rapi",
    "ShotKeeper membaca teks di tangkapan layar langsung di ponsel, mengelompokkannya, dan menghapus yang sementara saat Anda mau. Teks yang dibaca tidak pernah keluar dari perangkat Anda.",
    "Izinkan akses", "Buka setelan",
    "Kanan: simpan · Kiri: hapus · Atas: hapus dalam 7 hari", "%1$d tangkapan layar untuk ditinjau", "Semua beres!",
    "Simpan", "Hapus", "7 hari", "Urungkan",
    "Tangkapan layar yang kedaluwarsa dan yang Anda tandai. Tidak ada yang dihapus sebelum Anda konfirmasi.",
    "Tidak ada yang dihapus", "Hapus %1$d tangkapan layar", "Simpan", "%1$d tangkapan layar dihapus",
    "Simpan selama", "1 hari", "7 hari", "30 hari", "Selamanya",
    "%1$d h", "Dihapus dalam %1$d hari", "Disimpan selamanya",
    "Tangkapan layar disimpan · %1$s", "%1$d tangkapan layar baru", "Disimpan selamanya kecuali Anda memilih durasi.",
    "Tangkapan layar kedaluwarsa", "%1$d tangkapan layar siap dihapus. Ketuk untuk meninjau.",
    "Tangkapan layar baru", "Tangkapan layar kedaluwarsa",
    "Bahasa", "Bahasa ponsel", "Tanya saat ada tangkapan layar baru", "Notifikasi kecil dengan durasi 1, 7, dan 30 hari",
    "Pindahkan ke sampah dulu", "Tangkapan layar yang dihapus bisa dipulihkan selama 30 hari",
    "Lewati konfirmasi hapus", "Akses pengelolaan media: Android menghapus tanpa bertanya setiap kali",
    "Baca ulang semua tangkapan layar", "Tangkapan layar dan teksnya tetap di ponsel Anda. Internet hanya dipakai untuk menampilkan iklan.",
    "Salin teks", "Teks disalin", "Teks tidak ditemukan", "Tutup", "Pilihan privasi iklan",
]

T["ja"] = [
    "ライブラリ", "整理", "削除予定", "設定", "スクリーンショット内の文字を検索",
    "すべて", "お金", "コード・チケット", "レシピ・メモ", "ショッピング", "その他", "読み取り中…",
    "スクリーンショットはまだありません。新しいものは自動でここに表示されます。", "見つかりません",
    "文字を読み取り中… 残り %1$d 件",
    "一部の写真のみ許可されています。すべてのスクリーンショットを整理するには全体を許可してください。", "すべて許可",
    "スクリーンショットをすっきり整理",
    "ShotKeeper はスマホの中でスクリーンショットの文字を読み取り、分類し、一時的なものを指示どおりに片付けます。読み取った文字が端末の外に出ることはありません。",
    "アクセスを許可", "設定を開く",
    "右：残す · 左：削除 · 上：7日後に削除", "確認待ち %1$d 件", "すべて完了！",
    "残す", "削除", "7日", "元に戻す",
    "期限切れのものと削除に選んだもの。確認するまで何も削除されません。",
    "削除するものはありません", "%1$d 件を削除", "残す", "%1$d 件を削除しました",
    "保存期間", "1日", "7日", "30日", "ずっと",
    "%1$d日", "あと %1$d 日で削除", "ずっと保存",
    "スクリーンショットを保存 · %1$s", "新しいスクリーンショット %1$d 件", "期間を選ばなければずっと保存されます。",
    "期限切れのスクリーンショット", "%1$d 件を削除できます。タップして確認。",
    "新しいスクリーンショット", "期限切れのスクリーンショット",
    "言語", "スマホの言語", "新しいスクリーンショットで確認", "1・7・30日を選べる小さな通知",
    "まずゴミ箱へ移動", "削除したものは30日間復元できます",
    "削除の確認を省略", "メディア管理の権限：毎回確認せずに Android が削除します",
    "すべて読み直す", "スクリーンショットと文字はスマホ内に残ります。インターネットは広告の表示にのみ使われます。",
    "文字をコピー", "コピーしました", "文字が見つかりません", "閉じる", "広告のプライバシー設定",
]

T["ko"] = [
    "보관함", "정리", "삭제 예정", "설정", "스크린샷 속 글자 검색",
    "전체", "금융", "코드·티켓", "레시피·메모", "쇼핑", "기타", "읽는 중…",
    "아직 스크린샷이 없어요. 새 스크린샷이 여기에 자동으로 나타나요.", "결과 없음",
    "글자 읽는 중… %1$d개 남음",
    "일부 사진만 공유했어요. 모든 스크린샷을 정리하려면 전체를 허용하세요.", "전체 허용",
    "스크린샷을 깔끔하게",
    "ShotKeeper는 휴대폰 안에서 스크린샷의 글자를 읽고 분류하며, 원할 때 임시 스크린샷을 정리해요. 읽은 글자는 절대 기기 밖으로 나가지 않아요.",
    "접근 허용", "설정 열기",
    "오른쪽: 보관 · 왼쪽: 삭제 · 위: 7일 후 삭제", "확인할 스크린샷 %1$d개", "모두 정리했어요!",
    "보관", "삭제", "7일", "실행 취소",
    "기간이 지난 스크린샷과 직접 표시한 스크린샷이에요. 확인하기 전에는 아무것도 삭제되지 않아요.",
    "삭제할 항목 없음", "%1$d개 삭제", "보관", "%1$d개 삭제됨",
    "보관 기간", "1일", "7일", "30일", "계속",
    "%1$d일", "%1$d일 후 삭제", "계속 보관",
    "스크린샷 저장됨 · %1$s", "새 스크린샷 %1$d개", "기간을 고르지 않으면 계속 보관돼요.",
    "기간이 지난 스크린샷", "%1$d개를 삭제할 수 있어요. 탭해서 확인하세요.",
    "새 스크린샷", "기간이 지난 스크린샷",
    "언어", "휴대폰 언어", "새 스크린샷마다 묻기", "1·7·30일 선택이 있는 작은 알림",
    "먼저 휴지통으로 이동", "삭제한 스크린샷은 30일 동안 복구할 수 있어요",
    "삭제 확인 건너뛰기", "미디어 관리 권한: Android가 매번 묻지 않고 삭제해요",
    "모든 스크린샷 다시 읽기", "스크린샷과 글자는 휴대폰에 남아요. 인터넷은 광고 표시에만 사용돼요.",
    "글자 복사", "복사됨", "글자를 찾지 못했어요", "닫기", "광고 개인정보 선택",
]

T["zh-rCN"] = [
    "图库", "清理", "待删除", "设置", "搜索截图中的文字",
    "全部", "财务", "验证码和票据", "菜谱和笔记", "购物", "其他", "识别中…",
    "还没有截图。新截图会自动出现在这里。", "没有结果",
    "正在识别文字… 还剩 %1$d 张",
    "你只授权了部分照片。允许全部即可整理所有截图。", "允许全部",
    "让截图井井有条",
    "ShotKeeper 在手机本地识别截图中的文字并自动分类，按你的要求清理临时截图。识别的文字永远不会离开你的设备。",
    "允许访问", "打开设置",
    "右滑：保留 · 左滑：删除 · 上滑：7 天后删除", "还有 %1$d 张待整理", "全部整理完毕！",
    "保留", "删除", "7 天", "撤销",
    "已过期的截图和你标记的截图。在你确认之前不会删除任何内容。",
    "没有要删除的内容", "删除 %1$d 张截图", "保留", "已删除 %1$d 张截图",
    "保留时长", "1 天", "7 天", "30 天", "永久",
    "%1$d天", "%1$d 天后删除", "永久保留",
    "截图已保存 · %1$s", "%1$d 张新截图", "不选择时长则永久保留。",
    "截图已过期", "%1$d 张截图可以删除了。点按查看。",
    "新截图", "过期截图",
    "语言", "手机语言", "新截图时询问", "带有 1、7、30 天选项的小通知",
    "先移到回收站", "删除的截图在 30 天内可恢复",
    "跳过删除确认", "媒体管理权限：Android 删除时不再每次询问",
    "重新识别所有截图", "截图及其文字都留在你的手机上。网络仅用于展示广告。",
    "复制文字", "已复制", "未找到文字", "关闭", "广告隐私选项",
]


def xml_value(s):
    s = escape(s).replace("'", "\\'").replace('"', '\\"')
    if s.startswith("@") or s.startswith("?"):
        s = "\\" + s
    return s


def main():
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
    for lang, values in T.items():
        if len(values) != len(KEYS):
            sys.exit(f"{lang}: {len(values)} strings, expected {len(KEYS)}")
        folder = "values" if lang == "en" else f"values-{lang}"
        os.makedirs(os.path.join(root, folder), exist_ok=True)
        lines = ['<?xml version="1.0" encoding="utf-8"?>',
                 "<!-- Generated by tools/strings.py: edit the table there, not this file. -->",
                 "<resources>"]
        if lang == "en":
            lines.append('    <string name="app_name" translatable="false">ShotKeeper</string>')
        for k, v in zip(KEYS, values):
            fmt = ' formatted="true"' if "%1$" in v else ""
            lines.append(f'    <string name="{k}"{fmt}>{xml_value(v)}</string>')
        lines.append("</resources>")
        with open(os.path.join(root, folder, "strings.xml"), "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(lines) + "\n")
    print(f"{len(T)} languages x {len(KEYS)} strings")


if __name__ == "__main__":
    main()
