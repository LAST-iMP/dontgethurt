
package com.lastimp.dgh.forge.data;

import com.lastimp.dgh.common.capability.bodyPart.base.BodyCondition;
import com.lastimp.dgh.common.client.hotkey.KeyBinding;
import com.lastimp.dgh.common.entry.IEntry;
import com.lastimp.dgh.common.entry.register.ModEffects;
import com.lastimp.dgh.common.entry.register.ModItems;
import com.lastimp.dgh.common.entry.register.ModPotions;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.common.data.LanguageProvider;
import net.minecraftforge.registries.RegistryObject;

import static com.lastimp.dgh.common.tags.ModDamageType.*;

public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output, String modid, String locale) {
        super(output, modid, locale);
    }

    @Override
    protected void addTranslations() {
        this.add("itemGroup.dgh", "dgh");

        this.addConfigTranslations();

        this.add(BodyCondition.BURN.toString(), "烧伤");
        this.add(BodyCondition.INTERNAL_INJURY.toString(), "内伤");
        this.add(BodyCondition.OPEN_WOUND.toString(), "撕裂伤");
        this.add(BodyCondition.PASS_THROUGH.toString(), "贯穿伤");
        this.add(BodyCondition.BLEED.toString(), "出血");
        this.add(BodyCondition.INFECTION.toString(), "感染");
        this.add(BodyCondition.FOREIGN_OBJECT.toString(), "体内异物");
        this.add(BodyCondition.FRACTURE.toString(), "骨折");
        this.add(BodyCondition.INTENSE_PAIN.toString(), "剧痛");

        this.add(BodyCondition.BANDAGED.toString(), "绷带包扎");
        this.add(BodyCondition.BANDAGED_DIRTY.toString(), "脏绷带");
        this.add(BodyCondition.OINTMENT.toString(), "药膏涂抹");
        this.add(BodyCondition.HERB_BANDAGED.toString(), "草药涂抹");

        this.add(BodyCondition.BURN_RES.toString(), "烧伤吸收");
        this.add(BodyCondition.INTERNAL_RES.toString(), "内伤吸收");
        this.add(BodyCondition.OPEN_WOUND_RES.toString(), "外伤吸收");

        this.add(BodyCondition.BONE_DAMAGE.toString(), "骨损伤");
        this.add(BodyCondition.BONE_DEATH.toString(), "骨坏死");

        this.add(BodyCondition.SURGERY_INCISION.toString(), "手术切口");
        this.add(BodyCondition.CLAMPED_BLEEDING.toString(), "夹闭止血");
        this.add(BodyCondition.RETRACTED_SKIN.toString(), "皮肤牵开");
        this.add(BodyCondition.DRILLED_BONES.toString(), "骨骼钻孔");
        this.add(BodyCondition.SAWED_BONES.toString(), "骨锯开");

        this.add(BodyCondition.DISLOCATION.toString(), "脱臼");
        this.add(BodyCondition.PLASTER_CAST.toString(), "石膏固定");
        this.add(BodyCondition.ARTERIAL_BLEEDING.toString(), "动脉出血");
        this.add(BodyCondition.CLAMPED_ARTERIES.toString(), "动脉夹闭");
        this.add(BodyCondition.GANGRENE.toString(), "坏疽");
        this.add(BodyCondition.SURGICAL_AMPUTATION.toString(), "手术性截肢");
        this.add(BodyCondition.TRAUMATIC_AMPUTATION.toString(), "创伤性截肢");
        this.add(BodyCondition.CLAMP_PLATE.toString(), "夹板固定");

        this.add(BodyCondition.ANALGESIA.toString(), "镇痛");
        this.add(BodyCondition.RESPIRATORY_ARREST.toString(), "呼吸停止");
        this.add(BodyCondition.AORTIC_RUPTURE.toString(), "主动脉破裂");
        this.add(BodyCondition.HEARTRATE_INCREASE.toString(), "心率加快");
        this.add(BodyCondition.HEARTRATE_IRREGULAR.toString(), "心律不齐");
        this.add(BodyCondition.HEARTRATE_STOP.toString(), "心跳停止");
        this.add(BodyCondition.PNEUMOTHORAX.toString(), "气胸");
        this.add(BodyCondition.PNEUMOTHORAX_NEEDLE.toString(), "气胸针");

        this.add(BodyCondition.WITHDRAW.toString(), "戒断");
        this.add(BodyCondition.TRAUMATIC_SHOCK.toString(), "手术休克");
        this.add(BodyCondition.BRAIN_DAMAGE.toString(), "脑损伤");
        this.add(BodyCondition.COMA.toString(), "昏迷");

        this.add(BodyCondition.SEPSIS.toString(), "败血症");
        this.add(BodyCondition.HEMOTRANSFUSION.toString(), "输血性休克");
        this.add(BodyCondition.BLOOD_LOSS.toString(), "失血");
        this.add(BodyCondition.BLOOD_PRESSURE.toString(), "血压");
        this.add(BodyCondition.PH_LEVEL.toString(), "酸碱性");
        this.add(BodyCondition.IMMUNITY.toString(), "免疫力");
        this.add(BodyCondition.OPIATE_OVERDOSE.toString(), "阿片中毒");
        this.add(BodyCondition.OPIATE_ADDICTED.toString(), "阿片成瘾");
        this.add(BodyCondition.OXYGEN.toString(), "低血氧");
        this.add(BodyCondition.ANTIBIOTICS.toString(), "广谱抗生素");
        this.add(BodyCondition.HARDENER.toString(), "钢化");

        this.add(BodyCondition.BONE_WOOD.toString(), "木骨植入");
        this.add(BodyCondition.BONE_STONE.toString(), "石骨植入");
        this.add(BodyCondition.BONE_COPPER.toString(), "铜骨植入");
        this.add(BodyCondition.BONE_IRON.toString(), "铁骨植入");
        this.add(BodyCondition.BONE_GOLD.toString(), "金骨植入");
        this.add(BodyCondition.BONE_DIMOND.toString(), "钻骨植入");
        this.add(BodyCondition.BONE_NETHERITE.toString(), "下界骨植入");


        this.add("gui.dgh.health_gui.title", "健康状态");
        this.add(KeyBinding.KEY_CATEGORY_DGH, "DGH");
        this.add(KeyBinding.KEY_HEALTH_MENU, "健康面板");
        this.add(KeyBinding.KEY_GIVE_UP, "放弃生命");
        this.add(KeyBinding.KEY_CALL_FOR_HELP, "呼叫救援");
        this.add("dgh.book.medical_guide", "医疗指南");
        this.add("dgh.landing_text", "未经过审批，需要谨慎使用。");
        this.add(ModItems.HEALTH_SCANNER.get(), "健康扫描仪");
        this.add(ModItems.BLOOD_SCANNER.get(), "血液扫描仪");
        this.add(ModItems.BLOOD_PACK.get(), "血袋");
        this.add(ModItems.BLOOD_PACK_EMPTY.get(), "空血袋");
        this.add(ModItems.BANDAGE.get(), "绷带");
        this.add(ModItems.MORPHINE.get(), "吗啡");
        this.add(ModItems.GYPSUM.get(), "石膏");
        this.add(ModItems.SUTURE.get(), "缝合线");
        this.add(ModItems.OPERATING_BED_BLOCK_ITEM.get(), "手术床");
        this.add(ModItems.HEALTH_CARE_BAG.get(), "医疗包");
        this.add(ModItems.SURGERY_TOOL_BAG.get(), "手术工具包");
        this.add(ModItems.WOOD_WRENCH.get(), "木扳手");
        this.add(ModItems.SCALPEL.get(), "手术刀");
        this.add(ModItems.HEMOSTAT.get(), "止血钳");
        this.add(ModItems.RETRACTOR.get(), "牵开器");
        this.add(ModItems.SURGICAL_DRILL.get(), "手术钻");
        this.add(ModItems.TWEEZER.get(), "镊子");
        this.add(ModItems.BONE_IMPLANTS.get(), "骨骼植入物");
        this.add(ModItems.BONE_IMPLANTS_WOOD.get(), "木骨植入物");
        this.add(ModItems.BONE_IMPLANTS_STONE.get(), "石骨植入物");
        this.add(ModItems.BONE_IMPLANTS_COPPER.get(), "铜骨植入物");
        this.add(ModItems.BONE_IMPLANTS_IRON.get(), "铁骨植入物");
        this.add(ModItems.BONE_IMPLANTS_GOLD.get(), "金骨植入物");
        this.add(ModItems.BONE_IMPLANTS_DIMOND.get(), "钻骨植入物");
        this.add(ModItems.BONE_IMPLANTS_NETHERITE.get(), "下界合金骨植入物");
        this.add(ModItems.SURGERY_SAW.get(), "手术锯");
        this.add(ModItems.BONE_NATURAL.get(), "自然骨");
        this.add(ModItems.BONE_WOOD.get(), "木骨");
        this.add(ModItems.BONE_STONE.get(), "石骨");
        this.add(ModItems.BONE_COPPER.get(), "铜骨");
        this.add(ModItems.BONE_IRON.get(), "铁骨");
        this.add(ModItems.BONE_GOLD.get(), "金骨");
        this.add(ModItems.BONE_DIMOND.get(), "钻骨");
        this.add(ModItems.BONE_NETHERITE.get(), "下界合金骨");
        this.add(ModItems.NALOXONE.get(), "烯丙羟吗啡酮");
        this.add(ModItems.MEDICAL_STENT.get(), "医用支架");
        this.add(ModItems.TOURNIQUET.get(), "动脉止血带");
        this.add(ModItems.NEEDLE.get(), "气胸针");
        this.add(ModItems.DRAINAGE.get(), "引流管");
        this.add(ModItems.ADRENALINE.get(), "肾上腺素");
        this.add(ModItems.OXYGEN_MASK.get(), "急救呼吸气囊");
        this.add(ModItems.ANTIBIOTIC_OINTMENT.get(), "抗生素软膏");
        this.add(ModItems.ANTISEPTIC_SPRAYER.get(), "消毒喷雾器");
        this.add(ModItems.ANTISEPTIC.get(), "消毒剂");
        this.add(ModItems.AUTOPULSE.get(), "自动心肺复苏器");
        this.add(ModItems.ANTIBIOTICS.get(), "广谱抗生素");
        this.add(ModItems.LIMB_REF_BEG.get(), "器官储存箱");
        this.add(ModItems.HUMAN_HAND.get(), "手臂");
        this.add(ModItems.HUMAN_LEG.get(), "腿");
        this.add(ModItems.PLASTIC_SKIN.get(), "可塑人造皮肤");
        this.add(ModItems.ANTIBIOTIC_GLUE.get(), "抗生素凝胶");
        this.add(ModItems.STASIS_BAG.get(), "停滞袋");
        this.add(ModItems.WALKING_STICK.get(), "木拐");
        this.add(ModItems.STRETCHER.get(), "木担架");
        this.add(ModItems.MANNITOL.get(), "甘露醇");
        this.add(ModItems.AUTO_USE_BAG.get(), "便携医疗包");
        this.add(ModItems.MEDICINE_BAG.get(), "药剂包");
        this.add(ModItems.CLAMP.get(), "夹板");
        this.add(ModItems.GRASS_STRING.get(), "草绳");
        this.add(ModItems.HERB_BANDAGE.get(), "草药");
        this.add(ModItems.AED.get(), "电击除颤器");
        this.add(ModItems.FOOD_CONSUMER.get(), "健胃消食片");
        this.add(ModItems.FENTANYL.get(), "芬太尼");
        this.add(ModItems.HYPERZINE.get(), "加速粉剂");
        this.add(ModItems.HARDENER.get(), "钢化粉剂");
        this.add(ModItems.BRAIN.get(), "人类大脑");
        this.add(ModItems.EYE.get(), "人类眼睛");
        this.add(ModItems.SPINAL_CORD.get(), "人类脊髓");
        this.add(ModItems.HEART.get(), "人类心脏");
        this.add(ModItems.KIDNEY.get(), "人类肾");
        this.add(ModItems.LIVER.get(), "人类肝脏");
        this.add(ModItems.LUNGS.get(), "人类肺");
        this.add(ModItems.STOMACH.get(), "人类胃");
        this.add(ModItems.MUSCLE.get(), "人类肌肉");
        this.add(ModItems.NEURO.get(), "人类神经");
        this.add(ModItems.SKIN.get(), "人类皮肤");


        this.add(ModEffects.STAGGER_EFFECT.get(), "缓行");
        this.add(ModEffects.INTENSE_PAIN_EFFECT.get(), "剧痛");
        this.add(ModEffects.SWEATING_EFFECT.get(), "出汗");
        this.add(ModEffects.CRAVING_EFFECT.get(), "渴望");
        this.add(ModEffects.KEEP_LIVING_EFFECT.get(), "长生久视");
        this.add(ModEffects.CURE_EFFECT.get(), "重振旗鼓");
        this.add(ModEffects.PALE_SKIN_EFFECT.get(), "皮肤苍白");
        this.add(ModEffects.HARD_BREATH_EFFECT.get(), "呼吸困难");
        this.add(ModEffects.INCREASED_HEARTRATE_EFFECT.get(), "心跳加快");
        this.add(ModEffects.INFLAMMATION_EFFECT.get(), "炎症");
        this.add(ModEffects.FEVER_EFFECT.get(), "发烧");
        this.add(ModEffects.ADRENALINE_EFFECT.get(), "肾上腺素");
        this.add(ModEffects.ADRENALINE_ANTI_EFFECT.get(), "肾上腺素抵抗");
        this.add(ModEffects.COMBAT_STIMULANT_EFFECT.get(), "战斗兴奋剂");
        this.add(ModEffects.ANALGESIA_POISON_EFFECT.get(), "眩晕毒剂中毒");
        this.add(ModEffects.FOOD_CONSUMER_EFFECT.get(), "消食");

        this.addPotion(ModPotions.COMBAT_STIMULANT_POTION, "战斗兴奋剂");
        this.addPotion(ModPotions.ANALGESIA_POISON_POTION, "眩晕毒剂");

        this.add("death.attack."+OPEN_WOUND_DAMAGE.location(), "%1$s 的身体被撕碎了");
        this.add("death.attack."+INTERNAL_INJURY_DAMAGE.location(), "%1$s 体内一塌糊涂");
        this.add("death.attack."+BURN_DAMAGE.location(), "%1$s 变成了黑碳");
        this.add("death.attack."+BRAIN_DAMAGE.location(), "%1$s 变成了植物人");
        this.add("death.attack."+BLEED_DAMAGE.location(), "%1$s 失血过多");
        this.add("death.attack."+SURGERY_DAMAGE.location(), "%1$s 死于手术事故");
        this.add("death.attack."+CANT_BREATH_DAMAGE.location(), "%1$s 无法呼吸");

        this.add("death.attack."+OPEN_WOUND_DAMAGE.location()+".player", "%1$s 的身体被%2$s撕碎了");
        this.add("death.attack."+INTERNAL_INJURY_DAMAGE.location()+".player", "%1$s 的体内被%2$s打烂了");
        this.add("death.attack."+BURN_DAMAGE.location()+".player", "%1$s 被%2$s变成了黑碳");
        this.add("death.attack."+BRAIN_DAMAGE.location()+".player", "%1$s 被%2$s变成了植物人");
        this.add("death.attack."+BLEED_DAMAGE.location()+".player", "%1$s 由于%2$s失血过多");
        this.add("death.attack."+SURGERY_DAMAGE.location()+".player", "%1$s 死于手术事故");
        this.add("death.attack."+CANT_BREATH_DAMAGE.location()+".player", "%1$s 由于%2$s无法呼吸");

        this.add("entity.minecraft.villager.dgh.doctor", "医生");

        this.add("task.dgh.bring_to_bed", "猫车");
        this.add("task.dgh.bring_to_bed.desc", "把倒下的主人救回出生点");

        this.add("tooltip.dgh.open_resist", "%s 外伤格挡");
        this.add("tooltip.dgh.internal_resist", "%s 内伤格挡");
        this.add("tooltip.dgh.burn_resist", "%s 烧伤格挡");
        this.add("tooltip.dgh.open_tough", "%s 外伤格挡恢复");
        this.add("tooltip.dgh.internal_tough", "%s 内伤格挡恢复");
        this.add("tooltip.dgh.burn_tough", "%s 烧伤格挡恢复");

        this.add("tooltip.dgh.limb.stored", "储存的器官：");
        this.add("tooltip.dgh.limb.unpacked", "未储存器官数据");
        this.add("tooltip.dgh.limb.empty", "  · 无");
        this.add("tooltip.dgh.limb.unavailable", "无法读取器官数据");
        this.add("tooltip.dgh.limb.version", "不支持的肢体数据版本：%s");
        this.add("tooltip.dgh.limb.unknown", "无法识别的器官：%s");
        this.add("tooltip.dgh.limb.more", "还有 %s 个条目未显示");
    }

    private void addPotion(IEntry<Potion> potion, String translation) {
        String potionName = ModPotions.POTIONS.get(potion);
        // 普通药水
        this.add("item.minecraft.potion.effect." + potionName, translation);
        // 喷溅药水
        this.add("item.minecraft.splash_potion.effect." + potionName, "喷溅型" + translation);
        // 滞留药水
        this.add("item.minecraft.lingering_potion.effect." + potionName, "滞留型" + translation);
        // 药箭（如果你允许合成）
        this.add("item.minecraft.tipped_arrow.effect." + potionName, translation + "之箭");
    }

    private void addConfigTranslations() {
        boolean english = false;

        this.add("dgh.config.dgh",
                english ? "Don't Get Hurt Configuration" : "DGH配置");

        this.add("dgh.config.general",
                english ? "General Settings" : "通用设置");

        this.add("dgh.config.invalid",
                english ? "Invalid value or value out of range" : "数值无效或超出允许范围");

        this.add("dgh.config.not_loaded",
                english ? "Configuration is not loaded. Enter a world and try again."
                        : "配置尚未加载，请进入世界后再打开。");

        addConfigOption(english, "BODY_LIFE_FACTOR",
                "身体生命值系数", "Body Health Multiplier");
        addConfigOption(english, "TRADITION_HEALING",
                "原版回血直接治疗伤势", "Convert Vanilla Healing into Injury Treatment");
        addConfigOption(english, "HEALTH_SHIELD_REDU",
                "临时生命值衰减系数（越大越慢）", "Temporary Health Decay Factor (Higher Is Slower)");
        addConfigOption(english, "HEALING_FACTOR",
                "外部治疗倍率", "External Healing Multiplier");
        addConfigOption(english, "BANDAGE_ACC",
                "绷带治疗加速倍率", "Bandage Healing Multiplier");

        addConfigOption(english, "BURN_BLEED_RATIO",
                "烧伤出血系数", "Burn Bleeding Factor");
        addConfigOption(english, "INTERNAL_BLEED_RATIO",
                "内伤出血系数", "Internal Injury Bleeding Factor");
        addConfigOption(english, "OPEN_WOUND_BLEED_RATIO",
                "开放伤出血系数", "Open Wound Bleeding Factor");
        addConfigOption(english, "INTERNAL_FOOD_HEALING",
                "饱食度治疗加速倍率", "Food Healing Multiplier");
        addConfigOption(english, "BLEED_VOLUME_RATIO",
                "出血转化为失血的系数", "Bleeding to Blood Loss Factor");
        addConfigOption(english, "WITHDRAW_RATIO",
                "成瘾转化为戒断的系数", "Addiction to Withdrawal Factor");

        addConfigOption(english, "BASE_SELF_HEALING_TIME",
                "伤势自愈时间系数", "Injury Recovery Time Factor");
        addConfigOption(english, "BASE_MED_AVAILABLE_TIME",
                "药物持续时间系数", "Medicine Duration Factor");
        addConfigOption(english, "VOLUME_SELF_HEALING_TIME",
                "血容量与血压恢复时间系数", "Blood Volume and Pressure Recovery Time Factor");

        addConfigOption(english, "RESISTANCE_CONVERT_RATIO",
                "伤势治愈转化为抗性的系数", "Recovery to Resistance Factor");
        addConfigOption(english, "RESISTANCE_MAX",
                "抗性上限", "Maximum Resistance");

        addConfigOption(english, "BASE_DISLOCATION_THRESHOLD",
                "脱臼触发阈值", "Dislocation Threshold");
        addConfigOption(english, "BASE_FRACTURE_THRESHOLD",
                "骨折触发阈值", "Fracture Threshold");
        addConfigOption(english, "BASE_DISLOCATION_MAX_PROB",
                "脱臼概率上限", "Maximum Dislocation Chance");
        addConfigOption(english, "BASE_FRACTURE_MAX_PROB",
                "骨折概率上限", "Maximum Fracture Chance");
        addConfigOption(english, "FRACTURE_ARTERIAL_PROB",
                "骨折导致动脉出血的概率", "Arterial Bleeding Chance from Fractures");
        addConfigOption(english, "FRACTURE_BLOOD_RATIO",
                "动脉出血导致失血的速度", "Blood Loss Rate from Arterial Bleeding");
        addConfigOption(english, "BASE_PNEUMOTHORAX_PROB",
                "气胸发生概率", "Pneumothorax Chance");
        addConfigOption(english, "BASE_AMPUTATION_THRESHOLD",
                "创伤性截肢触发阈值", "Traumatic Amputation Threshold");
        addConfigOption(english, "BASE_AMPUTATION_MAX_PROB",
                "创伤性截肢概率上限", "Maximum Traumatic Amputation Chance");

        addConfigOption(english, "ALLOW_DOWN",
                "允许濒死倒地", "Allow Downed State");
        addConfigOption(english, "PLAYER_DOCTOR_HEALING",
                "允许医生村民治疗", "Enable Doctor Villager Treatment");
        addConfigOption(english, "BYPASS_BRAIN_DAMAGE_PROB",
                "头部贯穿伤导致脑损伤的概率", "Brain Damage Chance from Penetrating Head Injuries");
        addConfigOption(english, "BYPASS_FOREIGN_PROB",
                "贯穿伤产生体内异物的概率", "Foreign Object Chance from Penetrating Injuries");
        addConfigOption(english, "DOWN_GLOWING",
                "倒地时发光", "Glow While Downed");
        addConfigOption(english, "PLAYER_DOWN_MOVING",
                "允许倒地爬行", "Allow Crawling While Downed");
        addConfigOption(english, "DAMAGE_PART_STRICK_LEVEL",
                "受伤部位判定严格等级", "Hit Location Strictness");
        addConfigOption(english, "LIMITED_BODY_PART_VITALITY_LOST",
                "限制单个身体部位的生命力损失", "Limit Vitality Loss per Body Part");
        addConfigOption(english, "ENABLE_LIVING_EFFECT",
                "启用长生久视效果", "Enable the Keep Living Effect");
        addConfigOption(english, "ENABLE_SELF_SUICIDE",
                "允许放弃治疗", "Allow Giving Up");

        addConfigOption(english, "SMALL_CONDITION_X",
                "健康小人水平位置", "Body HUD X Position");
        addConfigOption(english, "SMALL_CONDITION_Y",
                "健康小人垂直位置", "Body HUD Y Position");
        addConfigOption(english, "SMALL_CONDITION_DISAPPEAR_DELAY",
                "健康小人显示时间（-1：常显，-2：隐藏）",
                "Body HUD Display Time (-1: Always, -2: Hidden)");

        addConfigOption(english, "ARMOR_RECALCULATE",
                "启用自定义护甲计算", "Enable Custom Armor Calculation");
        addConfigOption(english, "BLOCK_RECOVER_DELAY",
                "护甲格挡恢复延迟", "Armor Block Recovery Delay");
        addConfigOption(english, "BLOCK_RECOVER_SPEED",
                "护甲格挡恢复速度", "Armor Block Recovery Speed");
        addConfigOption(english, "HARDCORE_CAN_SELFHEAL_WHEN_DOWN",
                "允许倒地时自我治疗", "Allow Self-Treatment While Downed");
        addConfigOption(english, "UPDATE_RATE",
                "身体更新间隔（游戏刻）", "Body Update Interval (Ticks)");
    }

    private void addConfigOption(boolean english, String key, String chinese, String englishText) {
        this.add("dgh.config.option." + key, english ? englishText : chinese);
    }
}
