// SPDX-License-Identifier: Apache-2.0
package steakos.configuration

/** Help copy for the decided Gold desk model. */
class HelpGoldCopy {

    static final String KEY = 'gold.integration'

    static String title(String lang) {
        switch (lang) {
            case 'de': return 'Gold — eine Firma, viele Rollen'
            case 'es': return 'Gold — una parte, muchos roles'
            case 'pt': return 'Gold — uma parte, vários papéis'
            case 'hi': return 'Gold — एक पक्ष, कई भूमिकाएँ'
            case 'ja': return 'Gold — 1つの相手、複数の役割'
            case 'vi': return 'Gold — một bên, nhiều vai trò'
            default: return 'Gold — one party, many roles'
        }
    }

    static String body(String lang) {
        switch (lang) {
            case 'de': return DE
            case 'es': return ES
            case 'pt': return PT
            case 'hi': return HI
            case 'ja': return JA
            case 'vi': return VI
            default: return EN
        }
    }

    private static final String EN = '''# Gold — one party, many roles

Gold shows more of the same records. Moving from Bronze to Silver to Gold does not copy or delete your rows.

## Party and addresses
A customer, vendor, employee, and stakeholder are roles on one party. Bronze stores the party and the customer role. Gold reveals the other roles.

Addresses live in one book on that party. Bronze and Silver keep the text line. Gold lets you pick the address. The text line stays a snapshot. A lower metal does not clear a pick it cannot see.

## Kinds, not states
Kinds, reasons, classes, and audiences are company type codes under Admin catalogs. Quote, order, invoice, payment, stock, and bill stage stay fixed.

## How desks meet
A desk points at a record that already exists. It does not copy the name or the amount. The sales view shows open quotes, orders, invoices, and service cases. A configured price is a block on the quote. A shipment keeps its own promise date and an arrival date. Installed and serviced bills are a second list of the same bills. An asset is one record. Finance numbers are a tab. A strategy initiative points at standards, projects, and channels. A development project holds its gate and its design authority.

## Agents
An agent drafts the record. You see the draft on that desk and as a task on Platform. You accept it in both places. Accepting does not post money. You post a match or a depreciation separately. Accepting a stakeholder message sends it. Accepting a weekly analytics note only saves it.

Switches are listed on the Agents desk. Each one is off until you turn it on. Turning it off stops new drafts. Drafts you already accepted stay.
'''

    private static final String DE = '''# Gold — eine Firma, viele Rollen

Gold zeigt mehr von denselben Datensätzen. Der Wechsel von Bronze zu Silver zu Gold kopiert oder löscht keine Zeilen.

## Partei und Adressen
Kunde, Lieferant, Mitarbeiter und Interessent sind Rollen einer Partei. Bronze speichert die Partei und die Kundenrolle. Gold zeigt die weiteren Rollen.

Adressen liegen in einem Buch dieser Partei. Bronze und Silver behalten die Textzeile. Gold lässt die Adresse wählen. Die Textzeile bleibt eine Momentaufnahme. Ein niedrigeres Metall löscht keine Auswahl, die es nicht anzeigt.

## Arten, keine Status
Arten, Gründe, Klassen und Zielgruppen sind Firmencodes unter Admin-Kataloge. Angebot, Auftrag, Rechnung, Zahlung, Bestand und Stücklistenstufe bleiben fest.

## Wie Desks zusammentreffen
Ein Desk zeigt auf einen vorhandenen Datensatz. Name und Betrag werden nicht kopiert. Die Vertriebsansicht zeigt offene Angebote, Aufträge, Rechnungen und Servicefälle. Ein konfigurierter Preis ist ein Block auf dem Angebot. Eine Lieferung hat eigenes Versprechensdatum und ein Ankunftsdatum. Verbaute und gewartete Stücklisten sind eine zweite Liste derselben Stücklisten. Eine Anlage ist ein Datensatz. Die Finanzzahlen sind ein Reiter. Eine Strategieinitiative zeigt auf Standards, Projekte und Kanäle. Ein Entwicklungsprojekt trägt Gate und Designfreigabe.

## Agenten
Ein Agent entwirft den Datensatz. Der Entwurf liegt auf dem Desk und als Aufgabe auf Platform. Sie nehmen ihn an beiden Stellen an. Das Annehmen bucht kein Geld. Abgleich und Abschreibung buchen Sie getrennt. Eine Stakeholder-Nachricht wird beim Annehmen gesendet. Eine wöchentliche Analytics-Notiz wird nur gespeichert.

Schalter stehen auf dem Agents-Desk. Jeder ist aus, bis Sie ihn einschalten. Ausschalten stoppt neue Entwürfe. Angenommene Entwürfe bleiben.
'''

    private static final String ES = '''# Gold — una parte, muchos roles

Gold muestra más de los mismos registros. Pasar de Bronce a Plata y a Oro no copia ni borra filas.

## Parte y direcciones
Cliente, proveedor, empleado e interesado son roles de una parte. Bronce guarda la parte y el rol de cliente. Gold muestra los demás roles.

Las direcciones viven en un libro de esa parte. Bronce y Plata conservan la línea de texto. Gold permite elegir la dirección. El texto queda como copia. Un metal inferior no borra una elección que no muestra.

## Clases, no estados
Clases, motivos y audiencias son códigos de tipo de la empresa en los catálogos de Admin. Presupuesto, pedido, factura, pago, stock y etapa de lista de materiales siguen fijos.

## Cómo se unen los escritorios
Un escritorio apunta a un registro que ya existe. No copia el nombre ni el importe. Ventas muestra presupuestos, pedidos, facturas y casos de servicio abiertos. Un precio configurado es un bloque del presupuesto. Un envío tiene su propia fecha prometida y una fecha de llegada. Las listas instaladas y servidas son una segunda lista de las mismas listas. Un activo es un solo registro. Las cifras financieras son una pestaña. Una iniciativa estratégica apunta a estándares, proyectos y canales. Un proyecto de desarrollo lleva su puerta y su autoridad de diseño.

## Agentes
Un agente redacta el registro. El borrador está en el escritorio y como tarea en Platform. Usted lo acepta en ambos sitios. Aceptar no contabiliza dinero. El cruce y la amortización se contabilizan aparte. Aceptar un mensaje a un interesado lo envía. Aceptar la nota semanal de analítica solo la guarda.

Los interruptores están en el escritorio Agents. Cada uno está apagado hasta que usted lo enciende. Apagarlo detiene borradores nuevos. Los borradores ya aceptados permanecen.
'''

    private static final String PT = '''# Gold — uma parte, vários papéis

Gold mostra mais dos mesmos registos. Passar de Bronze para Silver e para Gold não copia nem apaga linhas.

## Parte e endereços
Cliente, fornecedor, empregado e interessado são papéis de uma parte. Bronze guarda a parte e o papel de cliente. Gold mostra os outros papéis.

Os endereços ficam num livro dessa parte. Bronze e Silver mantêm a linha de texto. Gold deixa escolher o endereço. O texto fica como cópia. Um metal inferior não apaga uma escolha que não mostra.

## Tipos, não estados
Tipos, motivos, classes e audiências são códigos da empresa nos catálogos de Admin. Cotação, encomenda, fatura, pagamento, stock e etapa da lista de materiais ficam fixos.

## Como as secretárias se encontram
Uma secretária aponta para um registo que já existe. Não copia o nome nem o valor. Vendas mostra cotações, encomendas, faturas e casos de serviço em aberto. Um preço configurado é um bloco da cotação. Uma expedição tem a sua data prometida e uma data de chegada. Listas instaladas e servidas são uma segunda lista das mesmas listas. Um ativo é um só registo. Os números financeiros são um separador. Uma iniciativa estratégica aponta para normas, projetos e canais. Um projeto de desenvolvimento traz a porta e a autoridade de desenho.

## Agentes
Um agente redige o registo. O rascunho fica na secretária e como tarefa em Platform. Aceita-o nos dois sítios. Aceitar não lança dinheiro. A correspondência e a depreciação lançam-se à parte. Aceitar uma mensagem a um interessado envia-a. Aceitar a nota semanal de analítica só a guarda.

Os interruptores estão na secretária Agents. Cada um fica desligado até o ligar. Desligar pára rascunhos novos. Rascunhos já aceites ficam.
'''

    private static final String HI = '''# Gold — एक पक्ष, कई भूमिकाएँ

Gold उन्हीं पंक्तियों को और दिखाता है। Bronze से Silver और Gold पर जाना पंक्तियाँ कॉपी या मिटाता नहीं।

## पक्ष और पते
ग्राहक, विक्रेता, कर्मचारी और हितधारक एक पक्ष की भूमिकाएँ हैं। Bronze पक्ष और ग्राहक भूमिका रखता है। Gold बाकी भूमिकाएँ दिखाता है।

पते उसी पक्ष की एक पुस्तक में रहते हैं। Bronze और Silver पाठ की पंक्ति रखते हैं। Gold पता चुनने देता है। पाठ एक प्रति रहता है। निचली धातु वह चयन नहीं मिटाती जिसे वह नहीं दिखाती।

## प्रकार, अवस्था नहीं
प्रकार, कारण, वर्ग और श्रोता Admin कैटलॉग के कंपनी कोड हैं। कोट, ऑर्डर, चालान, भुगतान, स्टॉक और बिल चरण स्थिर रहते हैं।

## डेस्क कैसे मिलते हैं
डेस्क पहले से मौजूद रिकॉर्ड की ओर इंगित करता है। नाम या राशि की प्रति नहीं बनती। बिक्री खुले कोट, ऑर्डर, चालान और सेवा मामले दिखाती है। कॉन्फ़िगर कीमत कोट का एक भाग है। शिपमेंट की अपनी वचन तिथि और आगमन तिथि होती है। स्थापित और सेवित बिल उसी बिल की दूसरी सूची हैं। संपत्ति एक रिकॉर्ड है। वित्त अंक एक टैब हैं। रणनीति पहल मानक, परियोजना और चैनल की ओर इंगित करती है। विकास परियोजना अपने गेट और डिज़ाइन अधिकार को रखती है।

## एजेंट
एजेंट रिकॉर्ड का मसौदा बनाता है। मसौदा डेस्क पर और Platform पर कार्य के रूप में दिखता है। आप दोनों जगह स्वीकार करते हैं। स्वीकार करने से धन पोस्ट नहीं होता। मिलान और मूल्यह्रास अलग पोस्ट होते हैं। हितधारक संदेश स्वीकार करते ही भेज दिया जाता है। साप्ताहिक विश्लेषण नोट केवल सहेजा जाता है।

स्विच Agents डेस्क पर हैं। प्रत्येक तब तक बंद है जब तक आप उसे चालू न करें। बंद करने से नए मसौदे रुकते हैं। स्वीकार किए मसौदे रहते हैं।
'''

    private static final String JA = '''# Gold — 1つの相手、複数の役割

Gold は同じ行をより多く表示します。Bronze から Silver、Gold へ上げても行はコピーも削除もされません。

## 相手と住所
顧客、仕入先、従業員、利害関係者は1つの相手の役割です。Bronze は相手と顧客の役割を保存します。Gold は残りの役割を表示します。

住所はその相手の1つの台帳にあります。Bronze と Silver は文字の行を残します。Gold では住所を選べます。文字は写しのままです。下位のメタルは見えない選択を消しません。

## 種類であり、状態ではない
種類、理由、分類、対象は管理カタログの会社コードです。見積、受注、請求、支払、在庫、部品表の段階は固定のままです。

## デスクのつながり
デスクは既にある記録を指します。名前や金額はコピーしません。営業は未完了の見積、受注、請求、サービス案件を表示します。構成価格は見積の一部です。出荷は独自の約束日と到着日を持ちます。設置済みとサービス済みの部品表は同じ部品表の別リストです。資産は1件の記録です。財務の数値はタブです。戦略施策は標準、プロジェクト、チャネルを指します。開発プロジェクトはゲートと設計権限を持ちます。

## エージェント
エージェントは記録の下書きを作ります。下書きはそのデスクと Platform のタスクに出ます。両方で承認します。承認ではお金は転記されません。照合と減価償却は別に転記します。利害関係者へのメッセージは承認すると送信されます。週次の分析メモは保存されるだけです。

スイッチは Agents デスクにあります。オンにするまで各スイッチはオフです。オフにすると新しい下書きは止まります。承認済みの下書きは残ります。
'''

    private static final String VI = '''# Gold — một bên, nhiều vai trò

Gold hiện thêm cùng các dòng đó. Lên từ Đồng sang Bạc rồi Vàng không sao chép và không xóa dòng.

## Bên và địa chỉ
Khách hàng, nhà cung cấp, nhân viên và bên liên quan là vai trò của một bên. Đồng lưu bên và vai trò khách hàng. Vàng hiện các vai trò còn lại.

Địa chỉ nằm trong một sổ của bên đó. Đồng và Bạc giữ dòng chữ. Vàng cho chọn địa chỉ. Dòng chữ là bản chụp. Kim loại thấp hơn không xóa lựa chọn mà nó không hiện.

## Loại, không phải trạng thái
Loại, lý do, lớp và đối tượng là mã loại của công ty trong danh mục Quản trị. Báo giá, đơn hàng, hóa đơn, thanh toán, tồn kho và giai đoạn bảng vật tư giữ nguyên.

## Các bàn làm việc gặp nhau
Một bàn trỏ tới bản ghi đã có. Không sao chép tên hay số tiền. Bán hàng hiện báo giá, đơn hàng, hóa đơn và vụ dịch vụ đang mở. Giá cấu hình là một khối trên báo giá. Lô hàng có ngày hứa riêng và ngày đến. Bảng đã lắp và đã bảo trì là danh sách thứ hai của cùng bảng đó. Tài sản là một bản ghi. Số tài chính là một thẻ. Sáng kiến chiến lược trỏ tới chuẩn, dự án và kênh. Dự án phát triển mang cổng và thẩm quyền thiết kế.

## Tác nhân
Tác nhân soạn bản ghi. Bản nháp nằm trên bàn và là việc trên Platform. Bạn chấp nhận ở cả hai nơi. Chấp nhận không ghi sổ tiền. Đối soát và khấu hao được ghi sổ riêng. Chấp nhận tin nhắn cho bên liên quan sẽ gửi tin. Chấp nhận ghi chú phân tích tuần chỉ lưu ghi chú.

Công tắc nằm trên bàn Agents. Mỗi công tắc tắt cho đến khi bạn bật. Tắt thì dừng bản nháp mới. Bản nháp đã chấp nhận vẫn còn.
'''
}
