package com.jinkoujue.nativeapp.core

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.sin

/**
 * 大六壬金口诀排盘内核 —— 与 web 版 www/jinkoujue.js（及 scripts/jinkoujue.py）逐函数对应。
 * 为保证可核对、可 JSON 存储，build() 返回嵌套 Map<String, Any?>，结构与 JS 对象完全一致。
 */
object Jinkoujue {

    const val GAN = "甲乙丙丁戊己庚辛壬癸"
    const val ZHI = "子丑寅卯辰巳午未申酉戌亥"

    val GAN_WX = linkedMapOf(
        '甲' to "木", '乙' to "木", '丙' to "火", '丁' to "火", '戊' to "土",
        '己' to "土", '庚' to "金", '辛' to "金", '壬' to "水", '癸' to "水"
    )
    val ZHI_WX = linkedMapOf(
        '子' to "水", '丑' to "土", '寅' to "木", '卯' to "木", '辰' to "土", '巳' to "火",
        '午' to "火", '未' to "土", '申' to "金", '酉' to "金", '戌' to "土", '亥' to "水"
    )
    val GAN_YY = linkedMapOf(
        '甲' to "阳", '乙' to "阴", '丙' to "阳", '丁' to "阴", '戊' to "阳",
        '己' to "阴", '庚' to "阳", '辛' to "阴", '壬' to "阳", '癸' to "阴"
    )
    val ZHI_YY = linkedMapOf(
        '子' to "阳", '丑' to "阴", '寅' to "阳", '卯' to "阴", '辰' to "阳", '巳' to "阴",
        '午' to "阳", '未' to "阴", '申' to "阳", '酉' to "阴", '戌' to "阳", '亥' to "阴"
    )
    val WX_SHENG = linkedMapOf("木" to "火", "火" to "土", "土" to "金", "金" to "水", "水" to "木")
    val WX_KE = linkedMapOf("木" to "土", "土" to "水", "水" to "火", "火" to "金", "金" to "木")

    val JIANG_NAMES = mapOf(
        "亥" to "登明", "戌" to "河魁", "酉" to "从魁", "申" to "传送", "未" to "小吉", "午" to "胜光",
        "巳" to "太乙", "辰" to "天罡", "卯" to "太冲", "寅" to "功曹", "丑" to "大吉", "子" to "神后"
    )
    val JIAN_TO_JIANG = mapOf(
        "寅" to "亥", "卯" to "戌", "辰" to "酉", "巳" to "申", "午" to "未", "未" to "午",
        "申" to "巳", "酉" to "辰", "戌" to "卯", "亥" to "寅", "子" to "丑", "丑" to "子"
    )

    val JIANG_GEJUE = mapOf(
        "亥" to "登明到丑病痿黄，到巳必主少阴亡，\n未上猪羊饶失散，戌方还出丑儿郎。\n登明无事莫追求，乞索求财仔细搜，\n妇人无淫性情善，木生金旺美中收。\n若逢土上争田宅，见火阴灾妇病休，\n亥为高楼及岭岗，胎伤贼盗小口亡。\n应在孟冬十月将，阴私鬼魅有逃亡。\n\n【主事：】\n·登明主田宅、文书、徵召事、争讼，主妇人婚姻，常为乞索物\n·登明为水星，见金、木则吉，见土主争斗，见水火主妇人病患，水在上难产，水在下吐血、自缢",
        "戌" to "河魁到丑魔神藏，申上军人夭寿郎，\n辰位宅边枯骨犯，徙刑卯上痛伤亡。\n河魁狱讼畜亡游，僧道奴仆贵贼搜，\n见墓尸骸逢水竟，木遭刑若主人忧。\n生合金火贫而富，若见刑冲定主悉，\n戌为妖魔宅为坟，须有官灾及病人，\n玄武更逢秋季里，神妖鬼怪哭声频。\n\n【主事：】\n·河魁主田宅、斗讼、坟墓、孤寡、僧人、武夫、骸骨之事\n·逢木主刑狱、口舌，逢水主争田土，见金火稍吉。为用爻吉主僧道、孤寡，凶主骗诈不实，亦为骸骨，或奴婢逃亡",
        "酉" to "从魁到午必田宅，子位阴私祸更多，\n巳上患痨兼自缢，到辰须是出师婆。\n从魁妇女索离休，火克阴私为此由，\n壮力女人多厚重，钗钏金银酒器求。\n从魁财帛事不明，阴人媒保口舌生，\n财散人离方始住，动在中秋辛与庚。\n\n【主事：】\n·从魁主妇人沉静、妇人钗钏、酒器，又主阴私之事、夫妇分离等\n·从魁为阴金，见水土主大吉，见木主口舌，见火主病患、失财，见合主阴私",
        "申" to "传送到戌为旺方，临子儿武乐刀枪。\n见午必主军人辈，到宅巳上患喉疮。\n传送有人奔走出，水土相生人宝贵。\n见火人灾病主沉，木来口舌凶晦至。\n道逢车碾卯寅冲，问觅军人巳午是。\n申为往还宅动移，丧服官病有呼招。\n逢水遇土相生喜，恶煞临申起祸殃。\n\n【主事：】\n·传送为行移、奔走之星，主出外移动，为人官贵。又主道路、疾病、音信等\n·传送又为金星，见土水吉。见木主口舌，见火主车碾、道路、损失。见金。主人灾病死，不利走失",
        "未" to "小吉临戌女守孤，临寅还主病声呼，\n有气婚姻申酉午，只迎卯上去师巫。\n小吉酒食来合会，婚姻妇女并交易，\n相生五谷物钱文，相会阴谋无不济。\n火金旺处喜庆逢，寅木官灾百事凶，\n若临水上竟田园，克者为列旺者是。\n未主婚姻宴会娱，丧服口愿有年余，\n将到季夏看神断，井院风窗枉守孤。\n\n【主事：】\n·小吉主妇人、婚姻喜美，妇女酒食宴会、五谷之属，土中物、村居、田舍、矮屋\n·小吉为土星，临金火主大吉，临水主争竞，临木主官事、破财、妻病",
        "午" to "胜光本位足资财，临寅必主名自来。\n申酉官灾须见血，子方马死产生灾。\n胜光发用忧惊恐，财帛文书信息临。\n富贵生和鞍刀事，宜居土木喜相逢。\n若逢金水屯粘病，马亡财失血光生。\n午为文状动官方，阴私信息定荣肠。\n到卯蕤宾丙丁日，妇人鞍马血脓疮。\n午为离地胜光乡，此运求财百事强。\n论讼入官须得理，在贤谒贵遇侯王。\n\n【主事：】\n·胜光主文书、财帛、信息、车马、服色，为人好利禄，主富贵。为用爻主远信文书、火光、文字、忧恐\n·胜光为午火，见木土则吉，见水主失财，妇病、马死，见金主灾病、惊恐",
        "巳" to "太乙临卯蛇禽现，亥上釜鸣光在楼。\n午位女家招外婿，子位幼妇女先休。\n太乙言是凶怪动，梦寐虚惊鸟雀鸣。\n妇人轻薄淫乱事，阴私传送走西东。\n若逢土木为文字，金水阴灾病患沉。\n上克下兮为之产，下克上兮口吐红。\n巳为忧虑失财惊，病临阴小影光生。\n四月失门才始旺，梦魂厨灶釜虚鸣。\n\n【主事：】\n·太乙主文书、梦寐，为妇女主轻薄妇淫乱，为火主窑灶，又主惊恐乞索\n·见土木则吉，见水主妇人疾病，见金主灾难",
        "辰" to "天罡到戌家不和，临于寅位畜伤多。\n见申奴婢须逃走，卯方病患肿疮魔。\n天罡战斗争文状，医药屠厨凶恶人。\n金火相生为小吉，木来舌事弟兄分。\n若逢水上争田土，斗打官灾寅卯刑。\n辰为斗讼恶人欺，家中不明防财帛。\n动在季春辰戌日，死亡人口竞田宅。\n\n【主事：】\n·天罡主医人、医药、斗讼、官司、文书、凶信，男主贫穷，女主丑婆，又主屠宰之家或无赖之徙\n·天罡为土，见金火则吉，见水主争田宅，见木主官司、牢狱\n·天罡临巳主有兵鬼作怪，因而为灾，兼灶神功，人口灾小女病",
        "卯" to "太冲本位后妇人，到于酉位必伤身。\n见临子位主见怪，居于宅位弟兄分。\n太冲劫煞伤人物，门户车船并桥木。\n见金口舌斗相争，入土伤财官事毒。\n若逢水上吉人来，断此无凶乃有福。\n卯主伤人贼盗财，阴私抗拒口舌灾。\n动在春分卯酉里，术人兄弟应时来。\n\n【主事：】\n·太冲主盗贼、劫财、门户、车船，又主分家之事，凶恶之星。\n·太冲五行属木，见水火无事，见金主口舌、失财，见土主官事、牢狱，见寅木主弟兄分居",
        "寅" to "寅为功曹号役人，临于传送必伤身。\n到亥便为猫入室，见戌还当犬出门。\n功曹官吏簿书司，贵重清高富贵奇。\n大树老翁医药者，相生火土喜无疑。\n见金口舌钱财散，无贵无官文学迟。\n寅为文字动官私，口愿神祗树影移。\n应在孟春甲乙日，贵人家长及僧师。\n\n【主事：】\n·功曹主官贵、吏人、老叟、医士、文字、信息，又主官事、口舌、坟土、林木等\n·见水火主清高，见金主口舌，见土主官事是非\n·功曹临贵人主印信之喜",
        "丑" to "大吉到戌为旺方，丑上面丑肝脂囊。\n临卯必须头顶秃，青龙位上有牛羊。\n大吉咒咀作冤仇，直蠢之人贵贱求。\n宜临鑫火生合吉，见水相争自有由。\n见木官灾详上下，五行生克课中谋。\n丑主比邻桥梁间，上人进身小人闲。\n必是竞争田产事，季冬丑未日灾殃。\n\n【主事：】\n·大吉主桥梁、道路、六畜、田宅、诅咒、僧尼、口舌之事\n·大吉一般主吉，见金火大吉，见水主争竞田土，见木主官事阴病",
        "子" to "神后临酉见金神，到寅儿主乐工文。\n戌上中央为病患，后妇辰主绝子孙。\n神后奸淫失望求，临子随波性逐流。\n若居金木重重吉，见土相争田与畴。\n入火妇灾阴患病，血光惊恐理中搜。\n子为奸狡不明白，定主婚姻有暗隔。\n必是促冬十一月，不然人死更遭贼。\n\n【主事：】\n·神后主人婚姻、阴私事，又主好淫、奸诈不明之事\n·神后为水，见木金大吉，见火主妇女有病，见土主争竞、田宅之事\n·神后临贵人主贵人有接引之喜"
    )

    data class Gui(val s: String, val n: String, val gz: String, val wx: String, val yy: String)
    val GUI_SHEN = listOf(
        Gui("贵", "天乙贵人", "己丑", "土", "阴"), Gui("螣", "螣蛇", "丁巳", "火", "阴"),
        Gui("朱", "朱雀", "丙午", "火", "阳"), Gui("六", "六合", "乙卯", "木", "阴"),
        Gui("勾", "勾陈", "戊辰", "土", "阳"), Gui("青", "青龙", "甲寅", "木", "阳"),
        Gui("空", "天空", "戊戌", "土", "阳"), Gui("白", "白虎", "庚申", "金", "阳"),
        Gui("常", "太常", "己未", "土", "阴"), Gui("玄", "玄武", "壬子", "水", "阳"),
        Gui("阴", "太阴", "辛酉", "金", "阴"), Gui("后", "天后", "癸亥", "水", "阴")
    )
    val GUI_START = mapOf(
        "甲" to listOf("丑", "未"), "戊" to listOf("丑", "未"), "庚" to listOf("丑", "未"),
        "乙" to listOf("子", "申"), "己" to listOf("子", "申"), "丙" to listOf("亥", "酉"),
        "丁" to listOf("亥", "酉"), "壬" to listOf("巳", "卯"), "癸" to listOf("巳", "卯"), "辛" to listOf("午", "寅")
    )
    val GUI_GEJUE = mapOf(
        "贵" to "天乙贵人喜庆多，投知参谒事皆和，\n须知接引来成就，旺相相生贵客多。\n天乙官私陈文状，谒贵投知去赛神，\n有克尊亲防病患，家中土地犯伤人。\n天乙求财看谒人，钱财信息徵召君，\n文字贤人酒食至，寒热头目疼痛真。",
        "螣" to "腾蛇妇女应阴私，火旺光明现怪尸，\n惊恐忧疑人口病，失物官灾须应之。\n腾蛇神动主忧疑，失物光明怪现之，\n小克病缠应小口，妇人争竞斗闲词。\n腾蛇惊恐梦多般，词讼囚系火异光，\n门户不安有民事，血疾头痛凶事多。",
        "朱" to "朱雀南方是火精，女人鞍马讼公庭，\n火光口舌须见血，飞乌文书是此情。\n朱雀口舌斗争来，文状人论火发灾，\n焰影辉煌照堂内，飞禽为祟病为阶。\n午为文状动官方，阴私信息定荣肠，\n到卯蕤宾丙丁日，妇人鞍马血脓疮。\n朱雀口舌书信息，印绶女人兼怪异，\n钱财飞鸟入官门，血光詈骂惊忧至。",
        "六" to "六合公吏应阳人，门上追呼官事临。\n成合婚姻事成就，若居囚死病呻吟。\n六合当位喜情欢，买卖交关和合安，\n成就婚姻须见水，被刑拘唤急趋官。\n卯主伤人贼盗财，阴私抗拒口舌灾，\n动在春分卯酉里，术人兄弟应时来。\n六合婚姻赏赐财，酒食交易合和谐，\n妇女阴私求事物，全身会众至亲来。",
        "勾" to "勾陈妇女爱争张，应得田宅竞土桑，\n两木上下来克紧，官灾妻女小丧亡。\n勾陈官事竞田庄，争斗家中妇族强，\n疑惑二心无定执，克来妇病怪财伤。\n辰为斗讼恶人欺，家中不明防财帛，\n动在季春辰戌日，死亡人口竞田宅。\n勾陈门打主勾连，争财入官为宅田，\n逃亡捕贼妇人事，血光痈肿及伤残。",
        "青" to "青龙富足贵人名，旺相资财喜自生，\n益禄官迁进人口，适逢百事尽欢荣。\n青龙受克事可藏，须损人财口舌详，\n旺相贵人来接引，克来争物被人伤。\n青龙婚姻书信求，和合金玉及求财，\n酒食妇人及赏赐，寒热不定吏使来。",
        "空" to "天空惊恐主先忧，辰戌临家主病忧，\n木克本神家长死，阴支受克妇人休。\n天空惊恐失精魂，奴婢逃亡屋作声，\n忧见驴骡僧见怪，主为凶事克虚惊。\n戌为妖魔宅为坟，须有官灾及病人，\n玄武更逢秋季里，神妖鬼陉哭声频。\n天空妖魔虚诈因，流遗虚耗走失陈，\n夫妻离散阴私事，怪精孤穹鬼乱入",
        "白" to "白虎当凶事不常，死丧道路见逃亡，\n临于本位重重祸，入木口舌入火伤。\n白虎闻丧道路中，亡人惊走失财凶，\n须忧边境逢兵革，灾危河魁被马冲。\n白虎丧门哀痛哀，财散道路口舌灾，\n斗打哭声剥爵事，官中见血谋我灾。",
        "常" to "太常阴人财帛喜，此星上式主亨通，\n不忧上下临金火，只怕木来重克凶。\n太常妇人酒食宴，婚姻口愿两相关，\n求就望成无不应，立于井灶犯中元。\n未主婚姻宴会娱，丧服口愿有年余，\n将到季夏看神断，井院风窗枉守孤。\n太常和合酒食宴，婚姻会众徵召迁，\n衣服钱财赏赐得，天神送福吉神来。",
        "玄" to "玄武阳人斜眼窥，有人谋害见逃移，\n被人盗贼妻女走，鬼动神来无不知。\n玄武鬼贼二事同，人论官灾状难穷，\n更临二水非为吉，金上逢之定不凶。\n玄武盗贼遭亡由，夫妻离散走央求，\n口舌伏匿官事起，肠虚腰痛足不周。",
        "阴" to "太阴妇女应金星，或吉或凶未见情，\n立于水上多招吉，木火人谋暗昧生。\n太阴同处丑未官，妇女妻财必信通，\n火主灾生木谋害，若临辰戌病深浓。\n太阴妇人主虚阴，阴私酒宴斗匿中，\n因讼奸祸丝绢嫁，不明女子哭声频。",
        "后" to "天后良家妇女名，为人多喜应财兴，\n婚姻嫁娶临金上，得位重重禄渐生。\n天后比和喜和谐，若乘木上必招财，\n病灾产厄须临土，金上逢之嫁娶来。\n天后妇人阴私多，衣服嫁娶不明过，\n酒食钱财水弱至，便利不定怎奈何。"
    )
    // 贵神核心所主（显示名索引）：标签|核心|辅助|颜色分类(good/warn/bad/gray)
    val GUI_CORE = mapOf(
        "贵人" to "官贵、尊长、贵人|官职、权贵、尊长、贵人相助。|领导、上级、长辈、官方机构、身份地位、提携、保护、权力。|good",
        "螣蛇" to "惊忧、怪异、虚惊|惊恐、怪异、梦寐、虚惊、火患。|疑虑、纠缠、反复、虚幻、精神不安(头痛)、异常现象、蛇虫|warn",
        "朱雀" to "文书、口舌、官事|文书、信息、言语、口舌、争辩、官非。|消息、信件、合同、诉讼、考试、宣传、名声、言语传播。|warn",
        "六合" to "婚姻、合作、和合|婚姻、嫁娶、和合、聚合。|合作、交易、中介、牵线搭桥、交友、联合、协议、撮合。|good",
        "勾陈" to "斗讼、争斗、田宅|战斗、争讼、纠纷、田宅。|土地、房屋、地产、官司、牵连、纠缠、阻滞、争夺、旧事。|warn",
        "青龙" to "财禄、喜庆、进益|财宝、钱财、俸禄、职位、喜庆。|收入、升迁、事业发展、贵重物品、婚庆、好消息、利益增长。|good",
        "天空" to "欺诈、虚假、逃亡|欺骗、虚诈、空虚、逃亡。|落空、无实、失信、虚名、空想、无人、失踪、事情没有着落。|gray",
        "白虎" to "伤灾、疾病、死丧|伤害、疾病、死亡、丧事、道路。|手术、血光、意外、凶险、暴力、交通、外出、道路上的危险。|bad",
        "太常" to "酒食、筵会、衣服|酒食、宴会、婚姻、衣服、礼仪。|饮食、聚餐、宴席、礼品、服装、婚庆、庆典、享受、日常生活用品|good",
        "玄武" to "盗贼、侵凌、暗伏|盗贼、偷窃、侵害、暗昧、隐藏。|失物、欺瞒、暗中行动、隐蔽之事、秘密、阴谋、私下交易|bad",
        "太阴" to "阴私、隐蔽、暗中|阴私、隐晦、私下之事。|女性、女性长辈、幕后人物、秘密、暗中帮助、隐秘场所、私下谋划。|gray",
        "天后" to "妇女、婚姻、阴私|妇女、婚姻嫁娶、女性、阴私。|家庭、女性亲属、孕产、衣服、酒食、钱财、隐蔽之地。|gray"
    )


    val WUZI = mapOf('甲' to '甲', '己' to '甲', '乙' to '丙', '庚' to '丙', '丙' to '戊', '辛' to '戊', '丁' to '庚', '壬' to '庚', '戊' to '壬', '癸' to '壬')

    val SANHE = mapOf(
        "寅" to "寅午戌", "午" to "寅午戌", "戌" to "寅午戌", "申" to "申子辰", "子" to "申子辰", "辰" to "申子辰",
        "巳" to "巳酉丑", "酉" to "巳酉丑", "丑" to "巳酉丑", "亥" to "亥卯未", "卯" to "亥卯未", "未" to "亥卯未"
    )
    val YIMA = mapOf("寅午戌" to "申", "申子辰" to "寅", "巳酉丑" to "亥", "亥卯未" to "巳")
    val JIE_SHA = mapOf("寅午戌" to "亥", "申子辰" to "巳", "巳酉丑" to "寅", "亥卯未" to "申")
    val YUE_DE = mapOf("寅午戌" to "丙", "亥卯未" to "甲", "申子辰" to "壬", "巳酉丑" to "庚")
    val TIAN_DE = mapOf(
        "寅" to listOf("丁"), "卯" to listOf("庚", "申"), "辰" to listOf("壬"), "巳" to listOf("辛"),
        "午" to listOf("癸", "亥"), "未" to listOf("甲"), "申" to listOf("癸"), "酉" to listOf("甲", "寅"),
        "戌" to listOf("丙"), "亥" to listOf("乙"), "子" to listOf("巳"), "丑" to listOf("庚")
    )
    val TIAN_MA = mapOf(
        "寅" to "午", "申" to "午", "卯" to "申", "酉" to "申", "辰" to "戌", "戌" to "戌",
        "巳" to "子", "亥" to "子", "午" to "寅", "子" to "寅", "未" to "辰", "丑" to "辰"
    )
    val WU_GUI = mapOf(
        "甲" to listOf("巳", "午"), "己" to listOf("巳", "午"), "乙" to listOf("寅", "卯"), "庚" to listOf("寅", "卯"),
        "丙" to listOf("子", "丑"), "辛" to listOf("子", "丑"), "丁" to listOf("戌", "亥"), "壬" to listOf("戌", "亥"),
        "戊" to listOf("申", "酉"), "癸" to listOf("申", "酉")
    )
    val TIAN_XI = mapOf(
        "寅" to listOf("戌", "亥", "子"), "卯" to listOf("戌", "亥", "子"), "辰" to listOf("戌", "亥", "子"),
        "巳" to listOf("丑", "寅", "卯"), "午" to listOf("丑", "寅", "卯"), "未" to listOf("丑", "寅", "卯"),
        "申" to listOf("辰", "巳", "午"), "酉" to listOf("辰", "巳", "午"), "戌" to listOf("辰", "巳", "午"),
        "亥" to listOf("未", "申", "酉"), "子" to listOf("未", "申", "酉"), "丑" to listOf("未", "申", "酉")
    )
    // 月支在季内的位次（孟/仲/季）：决定季组三支中哪一支为真天喜
    val TIAN_XI_MONTH_INDEX = mapOf(
        "寅" to 0, "卯" to 1, "辰" to 2,
        "巳" to 0, "午" to 1, "未" to 2,
        "申" to 0, "酉" to 1, "戌" to 2,
        "亥" to 0, "子" to 1, "丑" to 2
    )
    val SI_QIU = mapOf(
        "寅" to "丑", "卯" to "丑", "辰" to "丑", "巳" to "辰", "午" to "辰", "未" to "辰",
        "申" to "未", "酉" to "未", "戌" to "未", "亥" to "戌", "子" to "戌", "丑" to "戌"
    )
    val DA_KONG_WX = mapOf("庚辛申酉" to "金", "壬癸亥子" to "水")
    val TIAN_DE_HE = mapOf(
        "寅" to "壬", "卯" to "乙", "辰" to "丁", "巳" to "丙", "午" to "丁", "未" to "己",
        "申" to "戊", "酉" to "己", "戌" to "辛", "亥" to "庚", "子" to "辛", "丑" to "乙"
    )
    val YUE_DE_HE = mapOf("寅午戌" to "辛", "亥卯未" to "己", "申子辰" to "丁", "巳酉丑" to "乙")
    val SHENG_QI = ZHI.map { it.toString() to ZHI[(ZHI.indexOf(it) + 10) % 12].toString() }.toMap()
    val SI_QI = ZHI.map { it.toString() to ZHI[(ZHI.indexOf(it) + 4) % 12].toString() }.toMap()
    val FEI_LIAN = mapOf(
        "寅" to "戌", "卯" to "巳", "辰" to "午", "巳" to "未", "午" to "申", "未" to "酉",
        "申" to "辰", "酉" to "亥", "戌" to "子", "亥" to "丑", "子" to "寅", "丑" to "卯"
    )
    val ZAI_SHA = mapOf("寅午戌" to "子", "申子辰" to "午", "巳酉丑" to "卯", "亥卯未" to "酉")
    val JIE_MING = mapOf(
        "甲" to listOf("申", "酉"), "己" to listOf("申", "酉"), "乙" to listOf("午", "未"), "庚" to listOf("午", "未"),
        "丙" to listOf("辰", "巳"), "辛" to listOf("辰", "巳"), "丁" to listOf("寅", "卯"), "壬" to listOf("寅", "卯"),
        "戊" to listOf("子", "丑"), "癸" to listOf("子", "丑")
    )
    val TAO_HUA = mapOf("寅午戌" to "卯", "申子辰" to "酉", "巳酉丑" to "午", "亥卯未" to "子")
    val HUA_GAI = mapOf("寅午戌" to "戌", "申子辰" to "辰", "巳酉丑" to "丑", "亥卯未" to "未")
    val JIANG_XING = mapOf("寅午戌" to "午", "申子辰" to "子", "巳酉丑" to "酉", "亥卯未" to "卯")
    val PO_SUI = buildMap {
        "寅申巳亥".forEach { put(it.toString(), "酉") }
        "子午卯酉".forEach { put(it.toString(), "巳") }
        "辰戌丑未".forEach { put(it.toString(), "丑") }
    }
    val TIAN_SHE = mapOf(
        "寅" to "戊寅", "卯" to "戊寅", "辰" to "戊寅", "巳" to "甲午", "午" to "甲午", "未" to "甲午",
        "申" to "戊申", "酉" to "戊申", "戌" to "戊申", "亥" to "甲子", "子" to "甲子", "丑" to "甲子"
    )
    val SANG_CHE = mapOf(
        "寅" to "酉", "卯" to "酉", "辰" to "酉", "巳" to "子", "午" to "子", "未" to "子",
        "申" to "卯", "酉" to "卯", "戌" to "卯", "亥" to "午", "子" to "午", "丑" to "午"
    )
    val TIAN_YI_GUI = mapOf(
        "甲" to listOf("丑", "未"), "戊" to listOf("丑", "未"), "庚" to listOf("丑", "未"),
        "乙" to listOf("子", "申"), "己" to listOf("子", "申"), "丙" to listOf("亥", "酉"),
        "丁" to listOf("亥", "酉"), "壬" to listOf("卯", "巳"), "癸" to listOf("卯", "巳"), "辛" to listOf("午", "寅")
    )
    // 禄倒（太岁年干）：甲卯乙辰丙戊午、丁己未庚酉辛戌、壬子癸丑
    val LU_DAO = mapOf(
        "甲" to "卯", "乙" to "辰", "丙" to "午", "戊" to "午", "丁" to "未",
        "己" to "未", "庚" to "酉", "辛" to "戌", "壬" to "子", "癸" to "丑"
    )
    // 马倒（太岁年支三合）：寅午戌酉、申子辰卯、巳酉丑子、亥卯未午
    val MA_DAO = mapOf("寅午戌" to "酉", "申子辰" to "卯", "巳酉丑" to "子", "亥卯未" to "午")
    // 飞符（古题「飞符加年月日」，年/月/日干起）：甲巳、乙辰、丙卯、丁寅、戊丑、己午、庚未、辛申、壬酉、癸戌
    val FEI_FU = mapOf(
        "甲" to "巳", "乙" to "辰", "丙" to "卯", "丁" to "寅", "戊" to "丑",
        "己" to "午", "庚" to "未", "辛" to "申", "壬" to "酉", "癸" to "戌"
    )
    val TIAN_YI = ZHI.map { m -> m.toString() to ZHI[(ZHI.indexOf(m) + 8) % 12].toString() }.toMap()

    val JIE_LONGS = listOf(315, 345, 15, 45, 75, 105, 135, 165, 195, 225, 255, 285)
    val JIE_ZHI = "寅卯辰巳午未申酉戌亥子丑".toList()
    val ZHONG_LONGS = listOf(330, 0, 30, 60, 90, 120, 150, 180, 210, 240, 270, 300)
    val ZHONG_JIANG = "亥戌酉申未午巳辰卯寅丑子".toList()

    fun idxZ(z: Char) = ZHI.indexOf(z)
    fun idxZ(z: String) = ZHI.indexOf(z[0])
    fun idxG(g: Char) = GAN.indexOf(g)
    fun ganzhi(n: Int) = "${GAN[Math.floorMod(n, 10)]}${ZHI[Math.floorMod(n, 12)]}"
    fun ganAt(dayGan: Char, zhi: String): Char = GAN[Math.floorMod(idxG(WUZI[dayGan]!!) + idxZ(zhi), 10)]
    fun elOf(ch: Char): String = GAN_WX[ch] ?: ZHI_WX[ch] ?: ""
    fun yyOf(ch: Char): String = GAN_YY[ch] ?: ZHI_YY[ch] ?: ""

    data class TimeT(val y: Int, val mo: Int, val d: Int, val h: Int, val mi: Int)

    fun parseBJT(s: String?): TimeT {
        val r = Regex("^(\\d{4})-(\\d{2})-(\\d{2})[ T](\\d{2}):(\\d{2})").find(s ?: "")
            ?: throw IllegalArgumentException("时间格式应为 YYYY-MM-DD HH:MM")
        return TimeT(r.groupValues[1].toInt(), r.groupValues[2].toInt(), r.groupValues[3].toInt(), r.groupValues[4].toInt(), r.groupValues[5].toInt())
    }

    private val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear() }
    @Synchronized
    fun utcMs(y: Int, mo: Int, d: Int, h: Int = 0, mi: Int = 0): Long {
        utcCal.clear()
        utcCal.set(y, mo - 1, d, h, mi, 0)
        utcCal.set(Calendar.MILLISECOND, 0)
        return utcCal.timeInMillis
    }
    fun utcMs(t: TimeT) = utcMs(t.y, t.mo, t.d, t.h, t.mi) - 8L * 3600 * 1000

    fun solarLongitude(t: TimeT): Double {
        val jd = utcMs(t).toDouble() / 86400000.0 + 2440587.5 + 70.0 / 86400000.0
        val T = (jd - 2451545.0) / 36525.0
        val l0 = 280.46646 + 36000.76983 * T + 0.0003032 * T * T
        val M = Math.toRadians(357.52911 + 35999.05029 * T - 0.0001537 * T * T)
        val C = (1.914602 - 0.004817 * T - 0.000014 * T * T) * sin(M) +
                (0.019993 - 0.000101 * T) * sin(2 * M) + 0.000289 * sin(3 * M)
        val omega = Math.toRadians(125.04 - 1934.136 * T)
        var lon = (l0 + C - 0.00569 - 0.00478 * sin(omega)) % 360
        if (lon < 0) lon += 360
        return lon
    }

    fun sector(lon: Double, start: Int) = Math.floorMod(floor(((lon - start) % 360 + 360) % 360 / 30).toInt(), 12)
    fun monthBranch(t: TimeT): Char = JIE_ZHI[sector(solarLongitude(t), JIE_LONGS[0])]
    fun yuejiang(t: TimeT, boundary: String): Char = if (boundary == "jie") JIAN_TO_JIANG[monthBranch(t).toString()]!![0] else ZHONG_JIANG[sector(solarLongitude(t), ZHONG_LONGS[0])]

    fun yearPillars(t: TimeT): String {
        val lon = solarLongitude(t)
        val y = if (lon >= 285 && lon < 315) t.y - 1 else t.y
        return ganzhi(Math.floorMod(y - 1984, 60))
    }
    fun monthPillars(yearGan: Char, mb: Char): String {
        val start = mapOf('甲' to 2, '己' to 2, '乙' to 4, '庚' to 4, '丙' to 6, '辛' to 6, '丁' to 8, '壬' to 8, '戊' to 0, '癸' to 0)[yearGan]!!
        return "${GAN[Math.floorMod(start + idxZ(mb) - idxZ('寅'), 10)]}$mb"
    }
    fun hourBranch(t: TimeT): Char = ZHI[Math.floorMod((t.h + 1) shr 1, 12)]
    fun hourPillars(dayGan: Char, t: TimeT): String {
        val hb = hourBranch(t)
        return "${ganAt(dayGan, hb.toString())}$hb"
    }
    fun dayIndex(t: TimeT): Int {
        var d = utcMs(t.y, t.mo, t.d)
        if (t.h == 23) d += 86400000L
        val anchor = utcMs(2015, 5, 9)
        return Math.floorMod(21 + Math.round((d - anchor).toDouble() / 86400000.0).toInt(), 60)
    }
    fun pillarsFromTime(t: TimeT, boundary: String): Map<String, String> {
        val dayGz = ganzhi(dayIndex(t))
        val yearGz = yearPillars(t)
        val mb = monthBranch(t)
        return linkedMapOf(
            "年" to yearGz, "月" to monthPillars(yearGz[0], mb), "日" to dayGz,
            "时" to hourPillars(dayGz[0], t), "yj" to yuejiang(t, boundary).toString()
        )
    }

    fun jiangShen(yj: String, hourZhi: Char, difeng: String): Char =
        ZHI[Math.floorMod(idxZ(yj) + idxZ(difeng) - idxZ(hourZhi) + 120, 12)]

    fun guiShen(dayGan: Char, daytime: String, difeng: String): Map<String, Any> {
        val start = GUI_START[dayGan.toString()]!![if (daytime == "day") 0 else 1]
        val si = idxZ(start)
        val dir = if (listOf(11, 0, 1, 2, 3, 4).contains(si)) 1 else -1
        val steps = if (dir == 1) Math.floorMod(idxZ(difeng) - si, 12) else Math.floorMod(si - idxZ(difeng), 12)
        val gs = GUI_SHEN[steps % 12]
        return linkedMapOf(
            "起点支" to start, "方向" to (if (dir == 1) "顺" else "逆"), "步数" to steps,
            "简称" to gs.s, "全名" to gs.n, "干支" to gs.gz, "五行" to gs.wx, "阴阳" to gs.yy,
            "支" to gs.gz[1].toString()
        )
    }

    fun wangshuai(element: String, monthZhi: Char): String {
        val ling = ZHI_WX[monthZhi]
        if (element == ling) return "旺"
        if (WX_SHENG[ling] == element) return "相"
        if (WX_SHENG[element] == ling) return "休"
        if (WX_KE[element] == ling) return "囚"
        if (WX_KE[ling] == element) return "死"
        return "平"
    }

    fun neikeWangXing(els: List<String>): String? {
        val uniq = els.distinct()
        if (uniq.size == 1) return uniq[0]
        if (uniq.size == 4) {
            for (x in uniq) if (!uniq.any { y -> y != x && WX_KE[y] == x }) return x
            return null
        }
        if (uniq.size == 3) {
            for (x in uniq) {
                if (uniq.any { y -> y != x && WX_KE[x] == y } && !uniq.any { y -> y != x && WX_KE[y] == x }) return x
            }
            return null
        }
        if (uniq.size == 2) {
            val (a, b) = uniq
            val ca = els.count { it == a }; val cb = els.count { it == b }
            if (ca != cb) return if (ca > cb) a else b
            if (WX_KE[a] == b) return a
            if (WX_KE[b] == a) return b
            if (WX_SHENG[a] == b) return b
            if (WX_SHENG[b] == a) return a
        }
        return null
    }

    fun wangxiang(element: String, monthZhi: Char, pillars: Map<String, String>, neikeWang: String?, yuejiangZhi: String?): Map<String, Any> {
        val lingZhi = yuejiangZhi ?: monthZhi.toString()
        val yujiang = wangshuai(element, lingZhi[0])
        val yueling = wangshuai(element, monthZhi)
        val tags = mutableListOf<String>()
        if (element == ZHI_WX[monthZhi]) tags.add("四时旺")
        val shengWo = WX_SHENG.keys.first { WX_SHENG[it] == element }
        val sources = mutableListOf<String>()
        listOf("年", "月", "日", "时").forEach { label ->
            val gz = pillars[label]!!
            for (i in gz.indices) {
                if (elOf(gz[i]) == shengWo) sources.add(label + (if (i == 0) "干" else "支") + gz[i])
            }
        }
        if (sources.isNotEmpty()) tags.add("相生旺（得" + sources.joinToString("、") + shengWo + "生）")
        if (ZHI_WX[pillars["日"]!![1]] == shengWo) tags.add("随日辰旺")
        val kei = when {
            neikeWang == null || neikeWang == element -> "旺"
            WX_SHENG[neikeWang] == element -> "相"
            WX_SHENG[element] == neikeWang -> "休"
            WX_KE[element] == neikeWang -> "囚"
            WX_KE[neikeWang] == element -> "死"
            else -> "平"
        }
        return linkedMapOf(
            "月将旺衰" to yujiang, "月令旺衰" to yueling, "课内旺衰" to kei,
            "古法三旺" to tags, "课内旺行" to (neikeWang ?: "")
        )
    }

    fun xunkong(dayGz: String): Map<String, List<String>> {
        var n = 0
        for (i in 0 until 60) if (ganzhi(i) == dayGz) { n = i; break }
        val xun = Math.floorDiv(n, 10) * 10
        val shou = ganzhi(xun)
        val kong = listOf(ZHI[(idxZ(shou[1]) + 10) % 12].toString(), ZHI[(idxZ(shou[1]) + 11) % 12].toString())
        val big = when (shou) {
            "甲子", "甲午" -> "壬癸亥子".map { it.toString() }
            "甲申", "甲寅" -> "庚辛申酉".map { it.toString() }
            else -> emptyList()
        }
        return mapOf("kong" to kong, "big" to big)
    }

    // 四位强类型视图，供各 detect 函数使用
    data class F(val renyuan: Char, val shenGan: Char, val shenZhi: Char, val jiangGan: Char, val jiangZhi: Char,
                 val fang: Char, val shenShort: String, val shenFull: String)
    fun fourView(four: Map<String, Any?>): F {
        val shen = four["贵神"] as Map<*, *>
        val jiang = four["将神"] as Map<*, *>
        return F(
            (four["人元"] as String)[0], (shen["干支"] as String)[0], (shen["支"] as String)[0],
            (jiang["干"] as String)[0], (jiang["支"] as String)[0], (four["地分"] as String)[0],
            shen["简称"] as String, shen["全名"] as String
        )
    }

    fun shenshaTokens(pillars: Map<String, String>, positions: Map<String, String>): Map<String, List<String>> {
        val ny = pillars["年"]!![1]; val my = pillars["月"]!![1]; val dy = pillars["日"]!![1]
        val tokens = linkedMapOf<String, MutableList<String>>()
        val add = { name: String, marks: List<String> ->
            marks.forEach { m ->
                if (m.isEmpty()) return@forEach
                val lst = tokens.getOrPut(name) { mutableListOf() }
                if (!lst.contains(m)) lst.add(m)
            }
        }
        val hit = { mark: String? -> if (mark == null) emptyList() else positions.filter { it.value == mark }.keys.toList() }
        val sanDy = SANHE[dy.toString()]
        val sanMy = SANHE[my.toString()]
        val sanNy = SANHE[ny.toString()]
        add("驿马(日支)", hit(YIMA[sanDy]))
        add("劫煞(日支)", hit(JIE_SHA[sanDy]))
        add("天马(月)", hit(TIAN_MA[my.toString()]))
        TIAN_DE[my.toString()]!!.forEach { add("天德(月)", hit(it)) }
        add("月德(月)", hit(YUE_DE[sanMy]))
        // 天喜真假：月支在季内第几位，就取季组第几位为真，余两支为假
        val xiGroup = TIAN_XI[my.toString()]!!
        val xiTrue = xiGroup[TIAN_XI_MONTH_INDEX[my.toString()]!!]
        add("真天喜(月季)", hit(xiTrue))
        xiGroup.forEach { if (it != xiTrue) add("假天喜(月季)", hit(it)) }
        add("丧门(年支)", hit(ZHI[(idxZ(ny) + 2) % 12].toString()))
        add("吊客(年支)", hit(ZHI[(idxZ(ny) - 2 + 12) % 12].toString()))
        add("病符(年支)", hit(ZHI[(idxZ(ny) - 1 + 12) % 12].toString()))
        WU_GUI[pillars["日"]!![0].toString()]!!.forEach { add("五鬼(日干)", hit(it)) }
        add("天罗(日前一辰)", hit(ZHI[(idxZ(dy) - 1 + 12) % 12].toString()))
        add("地网(天罗冲)", hit(ZHI[(idxZ(dy) + 5) % 12].toString()))
        // 天旋地结（支组法）：两支同现方验，与起例法天罗地网并存，声明口径勿混算
        val allMarks = positions.values.toList()
        if (allMarks.contains("戌") && allMarks.contains("亥")) add("天旋(戌亥同现)", hit("戌") + hit("亥"))
        if (allMarks.contains("辰") && allMarks.contains("巳")) add("地结(辰巳同现)", hit("辰") + hit("巳"))
        add("四丘(季)", hit(SI_QIU[my.toString()]))
        val jieShaDy = JIE_SHA[sanDy]
        add("地煞(劫前五辰)", hit(if (jieShaDy != null) ZHI[(idxZ(jieShaDy) + 5) % 12].toString() else null))
        add("天医(月)", hit(TIAN_YI[my.toString()]))
        add("地医(天医冲)", hit(ZHI[(idxZ(TIAN_YI[my.toString()]!!) + 6) % 12].toString()))
        add("天德合(月)", hit(TIAN_DE_HE[my.toString()]))
        add("月德合(月)", hit(YUE_DE_HE[sanMy]))
        add("生气(月)", hit(SHENG_QI[my.toString()]))
        add("死气(月)", hit(SI_QI[my.toString()]))
        add("飞廉(月)", hit(FEI_LIAN[my.toString()]))
        add("灾煞(日支)", hit(ZAI_SHA[sanDy]))
        JIE_MING[pillars["日"]!![0].toString()]!!.forEach { add("截命灾煞(日干)", hit(it)) }
        // 天赦：完整干支起法（春戊寅/夏甲午/秋戊申/冬甲子），干、支须同时见于课内六字
        val she = TIAN_SHE[my.toString()]!!
        if (hit(she[0].toString()).isNotEmpty() && hit(she[1].toString()).isNotEmpty()) {
            add("天赦(季)", hit(she[0].toString()) + hit(she[1].toString()))
        }
        add("丧车(季)", hit(SANG_CHE[my.toString()]))
        // 禄倒/马倒：以太岁年干、年支起，落课内六字
        add("禄倒(年干)", hit(LU_DAO[pillars["年"]!![0].toString()]))
        add("马倒(年支)", hit(MA_DAO[sanNy]))
        // 飞符：以起课年/月/日干起，所落之支入课内六字即验（古题「飞符加年月日」）
        listOf(pillars["年"]!![0], pillars["月"]!![0], pillars["日"]!![0]).forEach { g ->
            add("飞符(年月日干)", hit(FEI_FU[g.toString()]))
        }
        val ganMarks = listOf(positions["人元"], positions["神干"], positions["将干"])
        if (ganMarks.contains("甲")) add("六甲(干)", hit("甲"))
        if (ganMarks.contains("丁")) add("六丁(干)", hit("丁"))
        return tokens.mapValues { it.value.toList() }
    }

    fun classifyShensha(tokens: Map<String, List<String>>): Map<String, List<String>> {
        val posToWei = mapOf("人元" to "人煞", "神干" to "贵煞", "神支" to "贵煞", "将干" to "将煞", "将支" to "将煞", "地分" to "地煞")
        val out = linkedMapOf("人煞" to mutableListOf<String>(), "贵煞" to mutableListOf(), "将煞" to mutableListOf(), "地煞" to mutableListOf())
        val order = listOf("天赦","天德","月德","天德合","月德合","天医","地医","生气","六甲","驿马","天马","真天喜","假天喜","桃花","禄倒","马倒","四丘","地煞","丧门","吊客","病符","死气","飞廉","劫煞","灾煞","五鬼","天罗","地网","天旋","地结","地医","截命灾煞","丧车","飞符","六丁")
        tokens.forEach { (name, ps) ->
            val short = name.split("(")[0]
            ps.forEach { p ->
                val wei = posToWei[p]
                if (wei != null && !out[wei]!!.contains(short)) out[wei]!!.add(short)
            }
        }
        out.forEach { (_, lst) ->
            lst.sortWith(compareBy { v -> val i = order.indexOf(v); if (i < 0) 99 else i })
        }
        return out.filter { it.value.isNotEmpty() }.mapValues { it.value.toList() }
    }

    fun detectDongs(f: F): Map<String, Any> {
        val e = ::elOf
        val wudong = mutableListOf<String>()
        if (WX_KE[e(f.renyuan)] == e(f.fang)) wudong.add("妻动(干克方)")
        if (WX_KE[e(f.shenZhi)] == e(f.renyuan)) wudong.add("官动(神克干)")
        if (WX_KE[e(f.shenZhi)] == e(f.jiangZhi)) wudong.add("贼动(神克将)")
        if (WX_KE[e(f.jiangZhi)] == e(f.shenZhi)) wudong.add("财动(将克神)")
        if (WX_KE[e(f.fang)] == e(f.renyuan)) wudong.add("鬼动(方克干)")
        val wudongGan = mutableListOf<String>()
        if (WX_KE[e(f.shenGan)] == e(f.jiangGan)) wudongGan.add("贼动(神干克将干)")
        if (WX_KE[e(f.jiangGan)] == e(f.shenGan)) wudongGan.add("财动(将干克神干)")
        if (WX_KE[e(f.shenGan)] == e(f.renyuan)) wudongGan.add("官动(神干克人元)")
        val sandong = mutableListOf<String>()
        if (WX_SHENG[e(f.fang)] == e(f.renyuan)) sandong.add("父母动(方生干)")
        if (WX_SHENG[e(f.renyuan)] == e(f.fang)) sandong.add("子孙动(干生方)")
        if (e(f.renyuan) == e(f.fang)) sandong.add("兄弟动(干方同气)")
        val wai = mutableListOf<String>(); val nei = mutableListOf<String>()
        listOf("人元" to f.renyuan, "贵神" to f.shenZhi).forEach { (an, a) ->
            listOf("将神" to f.jiangZhi, "地分" to f.fang).forEach { (bn, b) ->
                if (WX_KE[e(a)] == e(b)) wai.add(an + "克" + bn)
                if (WX_KE[e(b)] == e(a)) nei.add(bn + "克" + an)
            }
        }
        val elements = listOf(e(f.renyuan), e(f.shenZhi), e(f.jiangZhi), e(f.fang))
        val bichi = linkedMapOf<String, Int>()
        elements.distinct().forEach { x -> val c = elements.count { it == x }; if (c >= 2) bichi[x] = c }
        return linkedMapOf("五动" to wudong, "五动天干" to wudongGan, "三动" to sandong, "外战" to wai, "内战" to nei, "比合" to bichi)
    }

    fun detectGeshi(f: F): List<Map<String, String>> {
        val e = ::elOf; val sheng = WX_SHENG; val ke = WX_KE; val out = mutableListOf<Map<String, String>>()
        fun add(name: String, basis: String, note: String) { out.add(linkedMapOf("格局" to name, "依据" to basis, "主断" to note)) }
        fun pair(a: String, b: String, rel: String) = (rel == "生" && sheng[a] == b) || (rel == "克" && ke[a] == b)
        // 分局/合局只在四位之间：人元干、贵神支、将神支、地分支，星/将不取天干
        val es = e(f.shenZhi); val ej = e(f.jiangZhi); val eg = e(f.renyuan); val ef = e(f.fang)
        if (pair(es, eg, "生") && pair(ej, ef, "生")) add("分局相生", "贵神支生人元、将神支生地分", "一事分二、所趋各异；吉凶两派参旺衰空亡")
        if (pair(es, eg, "克") && pair(ej, ef, "克")) add("分局相克", "贵神支克人元、将神支克地分", "事一分为二，君子吉小人凶；利求官")
        if (pair(eg, es, "生") && pair(ef, ej, "生")) add("合局相生", "人元生贵神支、地分生将神支", "两事合一、同心同德，诸事大吉")
        if (pair(eg, es, "克") && pair(ef, ej, "克")) add("合局相克", "人元克贵神支、地分克将神支", "和中不和、先成后败、先合后散")
        val zi = idxZ(f.fang); val ji = idxZ(f.jiangZhi); val sh_i = idxZ(f.shenZhi)
        val zhi3 = setOf(f.fang, f.jiangZhi, f.shenZhi)
        val shun = ji == (zi + 1) % 12 && sh_i == (zi + 2) % 12
        val ni = ji == (zi - 1 + 12) % 12 && sh_i == (zi - 2 + 12) % 12
        if (shun) add("进连茹(顺)", "${f.fang}→${f.jiangZhi}→${f.shenZhi}顺连", "事体多顺、主将来；迟滞重叠")
        else if (ni) add("退连茹(逆)", "${f.shenZhi}→${f.jiangZhi}→${f.fang}逆连", "事体多逆、主已往；迟滞牵连")
        else {
            // 三支相连但次序错乱为跛脚连茹（含亥子丑跨界）
            val idxset = setOf(zi, ji, sh_i)
            var contig = false
            for (a in 0..11) {
                if (setOf(a % 12, (a + 1) % 12, (a + 2) % 12) == idxset) { contig = true; break }
            }
            if (contig) add("跛脚连茹", "${f.fang}${f.jiangZhi}${f.shenZhi}三支相连而序乱", "事体杂乱、节外生枝；迟滞牵连")
        }
        // 三刑：无恩（寅巳申）、持势（丑未戌）、无礼（子卯）、自刑（辰午酉亥）
        listOf(Triple("寅巳申", "无恩之刑(寅巳申)", "知恩不报、反目为仇、恩将仇报；血光灾祸、六亲无靠"),
               Triple("丑未戌", "持势之刑(丑未戌)", "仗势欺人、勾心斗角、欺诈官司、上下相压、感情不和")).forEach { (grp, name, note) ->
            val seen = grp.filter { zhi3.contains(it) }.toList()
            if (seen.size >= 2) add(name, "课内见" + seen.sortedBy { idxZ(it) }.joinToString("、") + "相刑", note)
        }
        if (zhi3.contains('子') && zhi3.contains('卯')) add("无礼之刑(子卯)", "课内子卯相刑", "无理取闹、尊卑不合、六亲反睦、斗讼官司；占婚异性纠缠、占孕损胎")
        listOf('辰', '午', '酉', '亥').forEach { z ->
            if (listOf(f.fang, f.jiangZhi, f.shenZhi).count { it == z } >= 2) add("自刑($z)", "课内两见$z", "自我伤害、自欺欺人、抑郁怪癖、意外争执、小事变大")
        }
        // 四绝：寅酉金绝、卯申木绝、子巳火绝、午亥水绝
        listOf(Triple("寅酉", "金绝(寅酉)", "文书道路伤灾、计划更改、半途而废、劳而无功"),
               Triple("卯申", "木绝(卯申)", "车马道路灾、破财、车伤盗损"),
               Triple("子巳", "火绝(子巳)", "男女情义断绝、惊恐、女子受侵害或失财"),
               Triple("午亥", "水绝(午亥)", "口舌取索、文字斗讼、惊恐不安")).forEach { (pair, name, note) ->
            if (zhi3.contains(pair[0]) && zhi3.contains(pair[1])) add(name, "${pair}相见为绝", note)
        }
        // 刑狱格（木入土）：辰戌临巳亥、上见木（青龙六合或甲乙木）
        if (listOf('巳', '亥').any { zhi3.contains(it) } && listOf('辰', '戌').any { zhi3.contains(it) } &&
            (f.renyuan == '甲' || f.renyuan == '乙' || e(f.shenZhi) == "木"))
            add("刑狱格(木入土)", "巳亥见辰戌、上见木", "官司牢狱、斗打口舌；见金主斩杀、见火血光、见水水灾、土在上主徒刑；冲破空亡或见天月德为解")
        val up = setOf(f.jiangZhi, f.shenZhi)
        val hasAny = { arr: List<Char> -> arr.any { zhi3.contains(it) } }
        if (f.fang == '酉' && up.contains('寅')) {
            if (hasAny(listOf('申'))) add("斩关", "酉上寅木、又见申金", "凶中得吉、关节开通、逃亡避罪")
            else add("关", "酉上见寅木", "出行不通、囚禁难出、病孕隔碍")
        }
        if (f.fang == '卯' && up.contains('戌')) {
            if (hasAny(listOf('寅', '辰'))) add("毁隔", "卯上戌土、又见寅辰木", "凶中得吉、望人立至")
            else add("隔", "卯上见戌土", "谒人不见、出行病孕不利")
        }
        if (f.fang == '卯' && up.contains('申')) {
            if (hasAny(listOf('巳', '午'))) add("破锁/叩键", "卯上申金、又见巳午火", "凶中得吉、遇赦脱困")
            else add("锁", "卯上见申金", "囚禁行人病孕不利、构囚")
        }
        if (f.jiangZhi == f.fang) add("将位伏吟", "将支=地分", "百事不动、隐伏未至")
        if (f.shenZhi == f.jiangZhi) add("星将伏吟", "神支=将支", "心欲动身不动、疑惑不决")
        if (zi == (ji + 6) % 12) add("反吟(将位)", "将支冲地分", "事反复、吉凶多不成、动摇不安")
        if (sh_i == (ji + 6) % 12) add("星将反吟", "神支冲将支", "内外不和、灾祸迅速")
        val ef2 = e(f.fang); val ej2 = e(f.jiangZhi); val es2 = e(f.shenZhi); val eg2 = e(f.renyuan)
        if (sheng[ef2] == ej2 && sheng[ej2] == es2 && sheng[es2] == eg2) add("层层生上", "方生将、将生神、神生干", "气运上行、求事得喜庆")
        else if (ke[ef2] == ej2 && ke[ej2] == es2 && ke[es2] == eg2) add("层层克上", "方克将、将克神、神克干", "逼迫出外、口舌官鬼之灾")
        if (sheng[eg2] == es2 && sheng[es2] == ej2 && sheng[ej2] == ef2) add("层层生下", "干生神、神生将、将生方", "福自上降、添人口财帛、行人归")
        else if (ke[eg2] == es2 && ke[es2] == ej2 && ke[ej2] == ef2) add("层层克下", "干克神、神克将、将克方", "自上迫下、迫而还乡、求索口舌")
        listOf("奇全(地上三奇)" to "乙丙丁", "德全(天上三奇)" to "甲戊庚", "义全(人间三奇)" to "壬癸辛").forEach { (name, grp) ->
            val three = listOf(f.renyuan, f.shenGan, f.jiangGan)
            if (three.distinct().size == 3 && grp.all { three.contains(it) }) add(name, "人元/神干/将干凑齐三奇", "利见大人、百事吉昌")
        }
        "寅午戌 亥卯未 巳酉丑 申子辰".split(" ").forEach { grp ->
            val inter = zhi3.filter { grp.contains(it) }
            if (inter.size == 3) add("三合全身", grp + "全", "事体已成、谋望有成；查妒合冲破")
            else if (inter.size == 2) {
                val miss = grp.first { !inter.contains(it) }
                val seen = inter.sortedBy { idxZ(it) }.joinToString("")
                add("三合破体(虚一待用)", "见" + seen + "缺" + miss, "待" + miss + "年月日时透出为应期")
            }
        }
        val benjia = mapOf('甲' to listOf('寅'), '乙' to listOf('卯'), '丙' to listOf('午'), '丁' to listOf('巳'),
            '戊' to listOf('辰', '戌'), '己' to listOf('丑', '未'), '庚' to listOf('申'), '辛' to listOf('酉'),
            '壬' to listOf('子'), '癸' to listOf('亥'))
        val zhiArr = zhi3.toList()
        if (zhiArr.size == 1 && (benjia[f.renyuan] ?: emptyList()).contains(zhiArr[0])) add("一类朝元", f.renyuan + "见三" + zhiArr[0], "事体重叠、闭伏不动；朝觐官方则吉")
        else if (setOf(e(f.renyuan), es2, ej2, ef2).size == 1) add("四位俱比", "四位皆" + ef2, "同类重叠、无生发、事多不成")
        return out
    }

    val JUGUAN_31 = mapOf(
        "水金" to listOf("三水一金", "文章科第、蟾宫折桂、得官荣贵；水在上主争讼"),
        "水木" to listOf("三水一木", "荣华、田庄浩大、子孙端美、家道兴旺"),
        "水火" to listOf("三水一火", "两说待考：一主家贫惨伤，一主水火既济、田宅富厚，按生克定"),
        "水土" to listOf("三水一土", "破家门、田庄破败、人亡恶死"),
        "火木" to listOf("三火一木", "相生反凶，家破财、残疾、阴人残患"),
        "火土" to listOf("三火一土", "破家财、人口多灾、田庄破尽"),
        "火金" to listOf("三火一金", "疾病疮痍、床枕呻吟、百事大凶"),
        "火水" to listOf("三火一水", "主不良、窃盗败露、刺配他乡"),
        "木土" to listOf("三木一土", "家贫、室中多行不良人"),
        "木水" to listOf("三木一水", "人少亡、作事无谋、虚诈取祸"),
        "木火" to listOf("三木一火", "乏资粮、家财破散"),
        "金水" to listOf("三金一水", "最不强、恶伤亡、夭折、官讼"),
        "金火" to listOf("三金一火", "一火克三金反主富贵、贵人接引，凶中取吉"),
        "金木" to listOf("三金一木", "软弱、头目之疾、阴人死伤"),
        "土水" to listOf("三土一水", "出刚强勇猛之人，遇丙丁发旺"),
        "土木" to listOf("三土一木", "乖张、破财无田产、兄弟不义"),
        "土金" to listOf("三土一金", "出英俊、聪慧有名声、文章科甲、家富吉庆")
    )
    val JUGUAN_22 = mapOf(
        "金水" to listOf("二水二金", "子孙多、妻美、家富贵、钱财粟帛，最吉"),
        "土木" to listOf("二木二土", "刑伤痨病、官事牢狱，大凶；一作二木二水，两说并存")
    )
    val JUGUAN_211_MAP = mapOf(
        "水|木土" to listOf("二水一木一土", "两说：一主性强少儿郎、以外姓为后；一主家道荣昌、资财进益"),
        "土|水木" to listOf("二土一水一木", "伤人口、疾病死丧、官事不绝，大凶"),
        "金|水木" to listOf("二金一水一木", "和会喜庆、子孙俊丽、田庄兴旺，吉"),
        "木|水土" to listOf("二木一水一土", "家中相争、妇女不端、儿孙向外"),
        "金|水火" to listOf("二金一水一火", "儿孙多病头疮、颠狂乱性，大凶"),
        "木|火土" to listOf("二木一火一土", "家荣昌、好善、进益田宅、求官有喜，吉"),
        "木|金水" to listOf("二木一水一金", "重重生上、子孙聪慧、田宅兴旺、资财喜庆，吉")
    )
    val WX_ORDER = mapOf("金" to 0, "木" to 1, "水" to 2, "火" to 3, "土" to 4)

    fun detectJuguan(f: F): Map<String, String>? {
        val els = listOf(elOf(f.renyuan), elOf(f.shenZhi), elOf(f.jiangZhi), elOf(f.fang))
        val cnt = els.distinct().associateWith { x -> els.count { it == x } }
        val vals = cnt.keys.sortedWith(compareBy({ -cnt[it]!! }, { WX_ORDER[it] ?: 9 }))
        val basis = "人元${els[0]}、神${els[1]}、将${els[2]}、方${els[3]}"
        if (vals.size == 1) return linkedMapOf("组合" to "四位纯${vals[0]}", "依据" to basis, "主断" to "同类重叠、无生发，见格局栏「四位俱比」")
        if (vals.size == 2 && cnt[vals[0]] == 3) {
            val (major, minor) = vals
            val hit = JUGUAN_31[major + minor] ?: listOf("三" + major + "一" + minor, "古诀未载，按聚行之势与异行之生克参断")
            return linkedMapOf("组合" to hit[0], "依据" to basis, "主断" to hit[1])
        }
        if (vals.size == 2) {
            var hit = JUGUAN_22[vals[0] + vals[1]] ?: JUGUAN_22[vals[1] + vals[0]]
            if (hit == null) hit = listOf("二" + vals[0] + "二" + vals[1], "古诀未载，按两行聚势及生克参断")
            return linkedMapOf("组合" to hit[0], "依据" to basis, "主断" to hit[1])
        }
        if (vals.size == 3) {
            val major = vals[0]; val others = vals.drop(1)
            var hit = JUGUAN_211_MAP[major + "|" + others[0] + others[1]] ?: JUGUAN_211_MAP[major + "|" + others[1] + others[0]]
            if (hit == null) {
                val sorted = others.sorted()
                hit = listOf("二" + major + "一" + sorted.joinToString("一"), "古诀未载，按聚行之势与余行生克参断")
            }
            return linkedMapOf("组合" to hit[0], "依据" to basis, "主断" to hit[1])
        }
        return null
    }

    val RUSHI = mapOf(
        "er" to mapOf("木" to "二木为爻求难得", "土" to "二土比和迟晚看", "金" to "二金刑克都无顺", "火" to "二火为灾百事残", "水" to "二水皆须为大吉"),
        "ru" to mapOf("水火" to "水来入火妇难安", "金木" to "金入木乡忧口舌", "火金" to "火临金位有屯迁", "木土" to "木来入土为刑狱", "土水" to "土行水上竞庄田"),
        "zhi" to mapOf("寅" to "但取寅申为贵客", "申" to "但取寅申为贵客", "子" to "子午卯酉吃食言", "午" to "子午卯酉吃食言", "卯" to "子午卯酉吃食言", "酉" to "子午卯酉吃食言", "巳" to "巳亥常为乞索物", "亥" to "巳亥常为乞索物", "未" to "小吉妇女酒食筵"),
        "gan" to mapOf("甲" to "甲乙为林单见树", "乙" to "甲乙为林单见树", "丙" to "丙丁旺处为高岭", "丁" to "丙丁旺处为高岭", "庚" to "庚辛为斜道亦详", "辛" to "庚辛为斜道亦详", "戊" to "戊己为坟看旺处", "己" to "戊己为坟看旺处", "壬" to "壬癸长河及沟涧", "癸" to "壬癸长河及沟涧"),
        "shen" to mapOf("贵" to "贵神神祠并宅道", "螣" to "前一螣蛇为窑灶", "朱" to "朱雀窝巢有刑伤", "六" to "六合树木看生死", "勾" to "勾陈渠涧土堆滩", "青" to "青龙神树并枪刃", "后" to "天后池塘涧水泉", "玄" to "玄武鬼神并图画", "常" to "太常酒食五谷昌", "白" to "白虎道路及刀剑", "空" to "天空庙宇道僧仙", "阴" to "太阴碓磨共相连")
    )

    val RUSHI_JIE = mapOf(
        "二木为爻求难得" to Pair("占课时须审四位，如四位内见二木，不宜求望，或难得也。假令地分在寅上，遁得太冲，是二木也。若贵神是水，水下生二木，卯为门户，应财在门，地分为寅，寅为财帛。此二木得水，化为生气，亦有喜事，七里应之。更人元见上神，又以财帛课论之。土为我身，更贵神克天后水，主客旺也。二木化为财帛，更逢克人元，必有大喜应之。虽有二木，又何难求？审而用之，慎毋执一。", "四位里出现两个木，多半主求谋难成、所求难得。但不可死看：若贵神是水来生木，木得生气反而转吉，主财在门户、有喜事；若再逢财帛之象克人元，反断大喜。所以要审查生扶与克制，不可执一。"),
        "二土比和迟晚看" to Pair("四位内见二土，主客作事迟晚，纵虽有成而主迟也。假令其家求财或财帛，于四位内见二土。或地分是土，或人元是水，却主有喜事两重也。更得贵神是木，木为主人，主自克财，土皆无气，财反遥克人元，主客又相生，故家财必得矣。虽见二土主迟滞，然求之立有大喜两重应之。", "四位见两个土，主事情办得慢，成了也偏迟。但也不一定坏——地分是土、人元是水反主两重喜事；贵神为木来克土、财反克人元、主客相生，家财可得。土主迟滞，看生克可以转吉。"),
        "二金刑克都无顺" to Pair("四位内见二金，主凶，又主不顺。假令人元是金，贵神亦是金，月将是木，更相刑杀，故凶，主亡妻，为二金克木故也。后取二金下克贵神，亦主破财，蚕丝不成。假令将神是金，贵神是金，人元是木，上克人元，亦为二金，须主官事，灾厄，更嫌恶煞交加，然客受刑责，占讼用之，我独吉矣。又加二金在两头，上下见水及土，主有喜事；又如水在中心，主家产女子；如土在中心，主子孙出外为商旅；女上下比和，必有进财添田土之喜，不然移宅应之。", "四位见两个金，多主凶、诸事不顺，比如二金克木主伤妻、破财。但若二金在两头、中间见水或土，反有喜：水在中心主得女子之财，土在中心主子孙外出经商，上下比和主进财添田或搬家。凶中也有变数。"),
        "二火为灾百事残" to Pair("谓四位见火为凶，二火虽凶，却不知见之，殊有喜者。假令南方午地为一火现，得伏吟胜光火，见临午地，若又得朱雀在上临其家，其人元又得土化为我身，其家必在富也。若二火二水，百无一好，亦主大凶。水上主失财，水下家不和。若二水在两头，主妇人生产。若二土在上，主夫妻不睦，须分离也。", "四位见两个火，一般断为灾、百事凋残。但火旺得地、朱雀临位、人元为土，反主其家富足。要看搭配：二火二水最凶，主失财、家不和；二水在两头主妇人生产，二土在上主夫妻不睦甚至分离。"),
        "二水皆须为大吉" to Pair("见二水不必便以喜用，不必便以凶断，须明神将，以定吉凶。四位之中见二水，或比和，或间隔，或冲刑，或被杀，或生或克，亦无体也。假令伏位是子，外为二水，上见二土，必伤人二口，又须破财，盗贼相谋害也。又如二火在上，必有官事分离之犹；如二木在上，出外求财大吉也；见二木内有青龙，主财帛；如见六合，只主成合婚姻，及会交关役吏，如见火在木上，主有女嫁出；占宅，主南面展出。又如二火在上，二水在下，必出劳病死者。二水在上，二火在下，出产死鬼，主妇嫌夫之象，又主火惊三两次也。", "四位见两个水，不可一见就断吉或凶，须看神将配合。二水被土克，主伤人破财、防贼；二木在上主出外求财大吉；二火在下主产厄、夫妻反目、火惊。水的吉凶全看上下所临。"),
        "水来入火妇难安" to Pair("水来克火，以巳火为将，立于四季土上，是火无根蒂，更被水来克，而人元不救，主妇人心痛死也。假令贵神带休衰气，而亥子来克，占身主父母死亡。三水上克下，火不能生，其家必主死三口，二水上克下主死二口，一水克二火只主事为灾，以上二说更要详旺相休囚而决。", "水克火，火在巳又临四季土而无根，被水克又无人元相救，主妇人心痛重症、老人之忧。克数越多灾越重（三水主三口、二水主二口）。须结合旺相休囚定轻重。"),
        "金入木乡忧口舌" to Pair("金入木乡，以申酉加临寅卯，内有冲刑。更上见朱雀、螣蛇，口舌斗争。或见辰戌发用，无不争讼也。", "申酉金临寅卯木，金克木又带冲刑，主口舌争斗；若再逢朱雀、螣蛇或辰戌发用，多主争讼官司。"),
        "火临金位有屯迁" to Pair("谓巳午火临申酉也，如上更见玄武，主贼谋文状论，或见官争田土而必失理。若现贵神，主许了口愿。若更见青龙，亦主官事为挠，或争财帛金银也。若更见六合，主官事门上追呼。若更见巳午，主忧怪血光。", "巳午火临申酉金，火克金。逢玄武主盗贼诬告、争田土理亏；逢贵神主还愿；逢青龙主官事牵连争财；逢六合主官府追呼；再见巳午主怪事血光。多是变动迁移之扰。"),
        "木来入土为刑狱" to Pair("木入土者，谓辰戌二神在巳亥上，又上见青龙六合，是为木入土也。更上见金，则其罪不轻，主斩杀厄。土在上主刑徒，又主争财帛，见火主血光。", "辰戌土在巳亥之上、又见青龙六合，为木入土。再见金罪重，主斩杀之厄；土在上主刑徒、争财；见火主血光。多主牢狱刑狱之事。"),
        "土行水上竞庄田" to Pair("谓辰戌丑未加临亥子也，主争田庄。如不见四季土，只勾陈临月将或亥子上同，或玄武临，大吉，亦同。又取朱雀临未，腾蛇临亥子，亦主争斗之事。", "辰戌丑未土临亥子水，土克水，主争夺田庄产业。若勾陈、玄武临之也同断；朱雀临未、螣蛇临亥子主争斗。问田产宅地与争讼时取用。"),
        "上克下兮从外入" to Pair("事有从外起者，有从内起者。凡人元克贵神、克将神，或重重自上克下，皆主事从外入也。凡将神克贵神，贵神克人元，或重重自下克上，皆主事从内起也。", "人元克贵神、克将神，或层层自上克下，主事情由外部、外人引起，从外头来。问事看外因、外来之人。"),
        "下克上兮向外边" to Pair("事有从外起者，有从内起者。凡人元克贵神、克将神，或重重自上克下，皆主事从外入也。凡将神克贵神，贵神克人元，或重重自下克上，皆主事从内起也。", "将神克贵神、贵神克人元，或层层自下克上，主事情由内部、自身引起，往外发展。问事看内因、家内之人。"),
        "客克主兮来索物" to Pair("此以身占言之，贵神为巳。以求财言之，即以贵神为财，人元为主。以主怒客，故来索物。以客伤主，故主畏避而客空还。凡有求索，皆详主客，主客不睦又何得之？", "以求财论，人元为主、贵神为财。主克客即下克上，主对方来索取、来讨要。凡有求索先看主客和否；主客不睦则所求难得。"),
        "主克客兮容空还" to Pair("此以身占言之，贵神为巳。以求财言之，即以贵神为财，人元为主。以主怒客，故来索物。以客伤主，故主畏避而客空还。凡有求索，皆详主客，主客不睦又何得之？", "主克客，对方畏惧躲避，求东西的人空手而回。问求财求事，主客相克、主强客弱时，多主落空无获。"),
        "四位相生百事吉" to Pair("凡四位相生，占无不吉，相克则无不凶。现看何位受克，克人元主官事，克贵神伤尊长，克将神伤妻，克地分伤小口。凶神有生，凶中独吉，吉神有克，吉中隐凶。", "四位上下相生，占事无不吉，主顺利有成；相克则不吉。还要看哪一位受克：克人元主官非、克贵神伤尊长、克将神伤妻、克地分伤小口。凶神得生是凶中有吉，吉神受克是吉中藏凶。"),
        "内有刑克忧患缠" to Pair("凡四位相生，占无不吉，相克则无不凶。现看何位受克，克人元主官事，克贵神伤尊长，克将神伤妻，克地分伤小口。凶神有生，凶中独吉，吉神有克，吉中隐凶。", "四位相克则不吉，看哪一位受克：克人元主官非、克贵神伤尊长、克将神伤妻、克地分伤小口。凶神得生是凶中有吉，吉神受克是吉中藏凶。"),
        "但取寅申为贵客" to Pair("寅为天吏，申为天城，故为贵客。小吉主妇人酒食宴会，亦可以邀候用也。子午卯酉为吃食果物类，巳亥为乞索之物，亦可以为财。射覆用此课，灾福亦准此。", "寅为天吏、申为天城，寅申主贵客、贵人来临，宜候贵、求见贵人。"),
        "子午卯酉吃食言" to Pair("寅为天吏，申为天城，故为贵客。小吉主妇人酒食宴会，亦可以邀候用也。子午卯酉为吃食果物类，巳亥为乞索之物，亦可以为财。射覆用此课，灾福亦准此。", "子午卯酉主饮食、果物之类。射覆问物可断为吃食果实，问事主宴饮口福。"),
        "巳亥常为乞索物" to Pair("寅为天吏，申为天城，故为贵客。小吉主妇人酒食宴会，亦可以邀候用也。子午卯酉为吃食果物类，巳亥为乞索之物，亦可以为财。射覆用此课，灾福亦准此。", "巳亥主乞讨、求索之物，也可引为财。问物主往来求讨之象。"),
        "小吉妇女酒食筵" to Pair("寅为天吏，申为天城，故为贵客。小吉主妇人酒食宴会，亦可以邀候用也。子午卯酉为吃食果物类，巳亥为乞索之物，亦可以为财。射覆用此课，灾福亦准此。", "小吉（未）主妇人、酒食、宴会，可用来邀约等候。问人主女性，问事主宴席。"),
        "甲乙为林单见树" to Pair("如人元元遁上，见甲乙行到本位，必为林木，如单见，或为双树子，或为单树子。如甲乙临水，其家必有菜园，内有小树子一棵。如甲乙行土上，其树必有枯枝。如甲乙临火，主有火，树子亦焦干，必然有溪。如临金亦主有树木，其树必虚空，多是槐树也。", "人元遁见甲乙临本位，主林木；临水主菜园小树，临土主枯枝，临火主焦树有溪，临金主空心槐树。问宅问物据此取象。"),
        "丙丁旺处为高岭" to Pair("亦行人元两遍，如见丙丁旺处，为有高岭横冈，若临子丑亦同，临午未为东西横，临寅卯辰巳申酉。戌亥为南北横。更水冲道，亦为水沟穿之，上有克为高冈，如丙丁临寅卯木位，必有山林也。", "人元见丙丁又当旺，主高岭山冈；临午未为东西横，临戌亥为南北横；被水冲为水沟，临寅卯木位有山林。问宅看地形高低。"),
        "庚辛为斜道亦详" to Pair("亦行人元两遍，其东西南北亦依前法。在四孟上见庚辛，其道必斜。又云干为大道，支为小道。如火对冲为岔道，必分头去也。如临本位，必为在道。若别位上见之，为小道也。", "人元见庚辛主道路，在四孟上其路必斜；干为大道、支为小道，逢火冲为岔道。问路问宅看道路走向。"),
        "戊己为坟看旺处" to Pair("亦行人元两遍，为法，若临旺处无克，必有山墓。课内死者患何病而死，亦依后占法断之。若要见着何色衣服，再以人元两度遁之，只用纳音推其颜色也。", "人元见戊己临旺而无克，主有山墓坟茔。可据课断亡者病因、衣服颜色（以纳音推）。"),
        "壬癸长河及沟涧" to Pair("人元见癸为河涧，纳音见水必有木。若被戊己对冲虎为道。又云河与道交遇，如见大吉，必有土桥。见太冲有船及桥，亦必有车。", "人元见壬癸主长河沟涧；纳音见水必有木。被戊己冲主道路交汇，见大吉有土桥，见太冲有船桥车。"),
        "贵神神祠并宅道" to Pair("贵神所临，主神祠庙宇、住宅道路之事。", "贵神一位带神祠、宅道之象，问宅看庙宇房舍，问路看大道，多与官方、尊长居处相关。"),
        "前一螣蛇为窑灶" to Pair("四位内各依所属，主争田土。如占宅必周而窖灶，占怀中所藏是瓦器。", "螣蛇主窑灶、瓦器。问宅宅周有窖灶，问怀中所藏为瓦器，兼主缠绕惊疑之事。"),
        "朱雀窝巢有刑伤" to Pair("朱雀所临，主窝巢、刑伤、口舌文书之事。", "朱雀主口舌、文书，又主鸟巢刑伤；问事主争讼文字，问物主巢窝火伤。"),
        "六合树木看生死" to Pair("六合所临，主树木，看其旺衰生死以断。", "六合主和合、树木；树木旺则生意，衰则死败。问事主合伙、婚姻和合。"),
        "勾陈渠涧土堆滩" to Pair("勾陈所临，主沟渠、土堆、滩地，主田土勾连。", "勾陈主田土、沟渠堆滩，又主勾连牵扯、迟滞争讼。"),
        "青龙神树并枪刃" to Pair("青龙所临，主神树、枪刃，主财禄喜事亦主兵刃。", "青龙主财禄、喜庆，又主神树枪刃；吉主进财得禄，凶主刀兵损伤。"),
        "天后池塘涧水泉" to Pair("天后所临，主池塘、涧水、泉源，主妇女财喜。", "天后主妇女、婚姻、财喜，又主池塘水泉；问事多主女性、暗财、和合。"),
        "玄武鬼神并图画" to Pair("玄武所临，主鬼神、盗贼、图画文书之事。", "玄武主盗贼、鬼神、暗昧，又主图画文书；问事主暗损、隐情、失盗。"),
        "太常酒食五谷昌" to Pair("太常所临，主酒食、五谷丰昌，主宴会喜事。", "太常主酒食、五谷、宴饮；问事主饮食丰足、喜庆聚会。"),
        "白虎道路及刀剑" to Pair("白虎所临，主道路、刀剑、丧凶之事。", "白虎主道路、刀剑、丧事、凶伤；问事主损伤争斗、道路奔波，多凶。"),
        "天空庙宇道僧仙" to Pair("天空所临，主庙宇、道观、僧仙之事，主虚诈。", "天空主庙宇、僧道、虚妄；问事主虚耗欺诈、方外之人。"),
        "太阴碓磨共相连" to Pair("太阴所临，主碓磨、阴私、妇女之事。", "太阴主阴私、妇女、暗事，又主碓磨器具；问事主隐情、女性、暗中谋划。"),
    )

    @Suppress("UNCHECKED_CAST")
    fun detectRushiGe(f: F, dong: Map<String, Any>): List<Map<String, String>> {
        val e = ::elOf
        val els = listOf(e(f.renyuan), e(f.shenZhi), e(f.jiangZhi), e(f.fang))
        val ganList = listOf(f.renyuan, f.shenGan, f.jiangGan)
        val ganEls = ganList.map(e)
        val out = mutableListOf<Map<String, String>>(); val seen = mutableSetOf<String>()
        fun add(txt: String, basis: String, layer: String = "主") {
            val key = layer + "|" + txt
            if (!seen.add(key)) return
            val info = RUSHI_JIE[txt]
            out.add(linkedMapOf("歌诀" to txt, "依据" to basis, "层" to layer,
                "解曰" to (info?.first ?: ""), "白话" to (info?.second ?: "")))
        }
        val order5 = listOf("金", "木", "水", "火", "土")
        val cnt = linkedMapOf<String, Int>()
        els.forEach { cnt[it] = (cnt[it] ?: 0) + 1 }
        order5.filter { cnt[it] == 2 }.forEach { x -> if (RUSHI["er"]!![x] != null) add(RUSHI["er"]!![x]!!, "四位见二" + x) }
        val elPresent = els.toSet()
        order5.forEach { a -> order5.forEach { b ->
            if (elPresent.contains(a) && elPresent.contains(b) && a != b && WX_KE[a] == b && RUSHI["ru"]!![a + b] != null) add(RUSHI["ru"]!![a + b]!!, "四位" + a + "克" + b)
        } }
        val ganPresent = ganEls.toSet()
        order5.forEach { a -> order5.forEach { b ->
            if (ganPresent.contains(a) && ganPresent.contains(b) && a != b && WX_KE[a] == b && RUSHI["ru"]!![a + b] != null) add(RUSHI["ru"]!![a + b]!!, "天干" + a + "克" + b, "天干")
        } }
        val wai = dong["外战"] as List<String>; val nei = dong["内战"] as List<String>; val wu = dong["五动"] as List<String>
        if (wai.isNotEmpty()) add("上克下兮从外入", "外战：" + wai.joinToString("、"))
        if (nei.isNotEmpty()) add("下克上兮向外边", "内战：" + nei.joinToString("、"))
        if (wu.any { it.startsWith("妻动") }) add("客克主兮来索物", "人元克地分")
        if (wu.any { it.startsWith("鬼动") }) add("主克客兮容空还", "地分克人元")
        var sheng = false; var ke = false
        for (i in els.indices) for (j in els.indices) if (i != j) {
            if (WX_SHENG[els[i]] == els[j]) sheng = true
            if (WX_KE[els[i]] == els[j]) ke = true
        }
        if (sheng) add("四位相生百事吉", "四位有相生")
        if (ke) add("内有刑克忧患缠", "四位有相克")
        if (RUSHI["zhi"]!![f.fang.toString()] != null) add(RUSHI["zhi"]!![f.fang.toString()]!!, "地分" + f.fang)
        if (RUSHI["gan"]!![f.renyuan.toString()] != null) add(RUSHI["gan"]!![f.renyuan.toString()]!!, "人元" + f.renyuan)
        if (RUSHI["shen"]!![f.shenShort] != null) add(RUSHI["shen"]!![f.shenShort]!!, "贵神" + f.shenFull)
        return out
    }

    fun chooseYongyao(f: F, convention: String): Map<String, Any> {
        val yy = listOf(f.renyuan, f.shenZhi, f.jiangZhi, f.fang)
        val ys = yy.map(::yyOf)
        val yang = ys.count { it == "阳" }
        val pos: Int; val rule: String
        if (yang == 3) { pos = ys.indexOf("阴"); rule = "三阳一阴取阴" }
        else if (yang == 1) { pos = ys.indexOf("阳"); rule = "三阴一阳取阳" }
        else if (convention == "alt") { pos = 2; rule = mapOf(0 to "纯阴取将神", 2 to "二阴二阳取将神", 4 to "纯阳取将神")[yang] ?: "" }
        else { pos = if (yang == 0 || yang == 2) 2 else 1; rule = mapOf(0 to "纯阴取将神", 2 to "二阴二阳取将神", 4 to "纯阳取贵神")[yang] ?: "" }
        val names = listOf("人元", "贵神", "将神", "地分")
        return linkedMapOf("位置" to names[pos], "rule" to rule, "阴阳" to ys, "各位阴阳" to names.indices.associate { names[it] to ys[it] })
    }

    fun build(opts: Map<String, String>): Map<String, Any> {
        val time = opts["time"] ?: ""
        val difeng = opts["difeng"] ?: "子"
        val boundary = opts.getOrDefault("boundary", "jie")
        val daytimeOpt = opts.getOrDefault("daytime", "auto")
        val convention = opts.getOrDefault("convention", "classic")
        val jiangGan = opts.getOrDefault("jiangGan", "yuejiang")
        val question = opts.getOrDefault("question", "")
        val yjOverride = opts.getOrDefault("yuejiang", "")

        val t = parseBJT(time)
        val p = pillarsFromTime(t, boundary)
        val pillars = linkedMapOf("年" to p["年"]!!, "月" to p["月"]!!, "日" to p["日"]!!, "时" to p["时"]!!)
        val yj = if (yjOverride.isNotEmpty() && idxZ(yjOverride) >= 0) yjOverride else p["yj"]!!
        val dayTime = if (daytimeOpt != "auto") daytimeOpt else if (idxZ(pillars["时"]!![1]) in 3..8) "day" else "night"
        val hourZhi = pillars["时"]!![1]
        val jsZhi = jiangShen(yj, hourZhi, difeng)
        val jsGan: Char
        if (jiangGan == "daygan") jsGan = ganAt(pillars["日"]!![0], jsZhi.toString())
        else {
            val steps = Math.floorMod(idxZ(difeng) - idxZ(hourZhi), 12)
            val yjGan = ganAt(pillars["日"]!![0], yj)
            jsGan = GAN[Math.floorMod(idxG(yjGan) + steps, 10)]
        }
        val gs = guiShen(pillars["日"]!![0], dayTime, difeng).toMutableMap()
        val gsGan = ganAt(pillars["日"]!![0], gs["支"] as String)
        gs["干"] = gsGan.toString()
        gs["干支"] = "$gsGan${gs["支"]}"
        val renyuan = ganAt(pillars["日"]!![0], difeng)
        val four = linkedMapOf<String, Any>(
            "人元" to renyuan.toString(), "贵神" to gs,
            "将神" to linkedMapOf("干" to jsGan.toString(), "支" to jsZhi.toString(), "干支" to "$jsGan$jsZhi", "月将" to yj, "月将名" to (JIANG_NAMES[yj] ?: "")),
            "地分" to difeng
        )
        val f = fourView(four)
        val monthZhi = pillars["月"]!![1]
        val fourEls = listOf(GAN_WX[renyuan]!!, gs["五行"] as String, ZHI_WX[jsZhi]!!, ZHI_WX[difeng[0]]!!)
        val nw = neikeWangXing(fourEls)
        val wang = linkedMapOf<String, Any>()
        listOf("人元", "贵神", "将神", "地分").forEachIndexed { i, name ->
            val el = fourEls[i]
            val xiang = wangxiang(el, monthZhi, pillars, nw, yj)
            wang[name] = linkedMapOf(
                "五行" to el, "旺衰" to xiang["课内旺衰"]!!, "课内旺行" to xiang["课内旺行"]!!,
                "月将旺衰" to xiang["月将旺衰"]!!, "月令旺衰" to xiang["月令旺衰"]!!,
                "课内旺衰" to xiang["课内旺衰"]!!, "古法三旺" to xiang["古法三旺"]!!
            )
        }
        val xk = xunkong(pillars["日"]!!)
        val positions = linkedMapOf(
            "人元" to renyuan.toString(), "神干" to (gs["干支"] as String)[0].toString(),
            "神支" to (gs["支"] as String), "将干" to jsGan.toString(), "将支" to jsZhi.toString(), "地分" to difeng
        )
        val tokens = shenshaTokens(pillars, positions)
        val dong = detectDongs(f)
        val built = linkedMapOf<String, Any>(
            "所占事项" to (question.ifEmpty { "（未提供）" }),
            "规则声明" to linkedMapOf("月将边界" to boundary, "昼夜" to dayTime, "用爻约定" to convention, "将干取法" to jiangGan, "旺衰基准" to "课内旺行", "日界" to "23:00 换日", "昼夜分界" to "卯时起昼、酉时起夜"),
            "四柱" to pillars,
            "月将" to linkedMapOf("支" to yj, "名" to (JIANG_NAMES[yj] ?: "")),
            "地分" to difeng, "四位" to four, "旺衰" to wang,
            "旬空" to xk["kong"]!!, "四大空亡" to xk["big"]!!,
            "用爻" to chooseYongyao(f, convention),
            "动象" to dong, "格局" to detectGeshi(f), "五行聚管" to (detectJuguan(f) ?: ""),
            "神煞" to tokens, "神煞分位" to classifyShensha(tokens)
        )
        val rushi = detectRushiGe(f, dong)
        built["入式歌"] = rushi
        return built
    }

    @Suppress("UNCHECKED_CAST")
    fun fmtText(result: Map<String, Any>): String {
        val p = result["四柱"] as Map<String, String>
        val f = result["四位"] as Map<String, Any>
        val w = result["旺衰"] as Map<String, Any>
        val kong = (result["旬空"] as List<String>).toSet()
        val big = (result["四大空亡"] as List<String>).toSet()
        val yy = mapOf("阳" to "+", "阴" to "-")
        val yw = (result["用爻"] as Map<String, Any>)["位置"] as String
        val yj = (result["月将"] as Map<String, Any>)["支"] as String
        val bigShort = DA_KONG_WX[big.joinToString("")] ?: (big.joinToString("、").ifEmpty { "无" })
        fun mark(text: String): String {
            val parts = mutableListOf<String>()
            if (text.any { kong.contains(it.toString()) }) parts.add("空")
            if (text.any { big.contains(it.toString()) }) parts.add("大空（$bigShort）")
            return parts.joinToString(" ")
        }
        fun line(label: String, gz: String, shen: String, yyv: String, wx: String, wang: String, isYong: Boolean, kongMark: String): String {
            val fs = "\u3000"
            var head = label + "：" + (if (shen.isNotEmpty()) gz else fs + gz) + (if (shen.isNotEmpty()) fs + shen else "")
            if (isYong) head += fs + "用"
            head += fs.repeat(maxOf(1, 12 - head.length))
            return (head + yyv + " " + wx + " " + wang + "  " + kongMark).trimEnd()
        }
        val nw = (w["人元"] as Map<String, Any>)["课内旺行"] as String
        val shen = f["贵神"] as Map<String, Any>
        val jiang = f["将神"] as Map<String, Any>
        val lines = mutableListOf<String>()
        lines.add("${p["年"]}年 ${p["月"]}月 ${p["日"]}日 ${p["时"]}时")
        val kongText = (result["旬空"] as List<String>).joinToString("、")
        lines.add("空亡:$kongText / 四大空亡:$bigShort / 月将:$yj / 课内:${nw}旺")
        lines.add("")
        fun wa(name: String) = w[name] as Map<String, Any>
        lines.add(line("人元", f["人元"] as String, "", yy[GAN_YY[(f["人元"] as String)[0]]]!!, wa("人元")["五行"] as String, wa("人元")["旺衰"] as String, yw == "人元", mark(f["人元"] as String)))
        lines.add(line("贵神", shen["干支"] as String, shen["全名"] as String, yy[shen["阴阳"] as String]!!, wa("贵神")["五行"] as String, wa("贵神")["旺衰"] as String, yw == "贵神", mark(shen["干支"] as String)))
        lines.add(line("将神", jiang["干支"] as String, JIANG_NAMES[jiang["支"] as String] ?: "", yy[ZHI_YY[(jiang["支"] as String)[0]]]!!, wa("将神")["五行"] as String, wa("将神")["旺衰"] as String, yw == "将神", mark(jiang["干支"] as String)))
        lines.add(line("地分", f["地分"] as String, "", yy[ZHI_YY[(f["地分"] as String)[0]]]!!, wa("地分")["五行"] as String, wa("地分")["旺衰"] as String, yw == "地分", mark(f["地分"] as String)))
        lines.add("")
        val fenwei = result["神煞分位"] as Map<String, List<String>>
        listOf("人煞", "贵煞", "将煞", "地煞").forEach { wei ->
            val vals = fenwei[wei]
            if (vals != null && vals.isNotEmpty()) lines.add(wei + "：" + vals.joinToString("、"))
        }
        lines.add("")
        val dong = result["动象"] as Map<String, Any>
        val wu = dong["五动"] as List<String>
        val wdg = dong["五动天干"] as List<String>
        val san = dong["三动"] as List<String>
        lines.add("五动：" + (wu.map { it.split("(")[0] }.joinToString("、").ifEmpty { "无" }))
        if (wdg.isNotEmpty()) lines.add("五动(天干)：" + wdg.joinToString("、"))
        lines.add("三动：" + (san.map { it.split("(")[0] }.joinToString("、").ifEmpty { "无" }))
        lines.add("")
        lines.add("── 断课参考 ──")
        lines.add("用爻：$yw（${(result["用爻"] as Map<String, Any>)["rule"]}）")
        val rushi = result["入式歌"] as List<Map<String, String>>
        val mainR = rushi.filter { (it["层"] ?: "主") == "主" }
        val ganR = rushi.filter { it["层"] == "天干" }
        if (mainR.isNotEmpty()) { lines.add("入式歌："); mainR.forEach { lines.add("· " + it["歌诀"]) } }
        if (ganR.isNotEmpty()) { lines.add("入式歌·天干："); ganR.forEach { lines.add("· " + it["歌诀"]) } }
        val geshi = result["格局"] as List<Map<String, String>>
        if (geshi.isNotEmpty()) {
            lines.add("格局：")
            geshi.forEach { lines.add("· ${it["格局"]}：${it["依据"]}，${it["主断"]}") }
        }
        val jg = result["五行聚管"]
        if (jg is Map<*, *> && jg.isNotEmpty()) {
            val note = jg["主断"]?.toString().orEmpty()
            if (!note.contains("古诀未载")) lines.add("五行聚管：${jg["组合"]}（${jg["依据"]}）：${note}")
        }
        var gejue = ""
        if (yw == "将神") gejue = JIANG_GEJUE[jiang["支"] as String] ?: ""
        else if (yw == "贵神") gejue = GUI_GEJUE[shen["简称"] as String] ?: ""
        if (gejue.isNotEmpty()) { lines.add("用爻歌诀："); lines.add(gejue) }
        return lines.joinToString("\n")
    }
}
