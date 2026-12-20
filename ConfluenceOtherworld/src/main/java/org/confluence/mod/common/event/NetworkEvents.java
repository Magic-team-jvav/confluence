package org.confluence.mod.common.event;

import org.confluence.mod.integration.jei.RecipeTransferPacketC2S;
import org.confluence.mod.network.AskForSoftcorePacket;
import org.confluence.mod.network.c2s.*;
import org.confluence.mod.network.s2c.*;
import org.mesdag.portlib.event.PortEventBusSubscriber;
import org.mesdag.portlib.event.PortSubscribeEvent;
import org.mesdag.portlib.event.network.PortRegisterPayloadHandlersEvent;
import org.mesdag.portlib.network.PortPayloadHandler;

@PortEventBusSubscriber
public final class NetworkEvents {
    @PortSubscribeEvent
    private static void registerPayloadHandlers(PortRegisterPayloadHandlersEvent event) {
        PortPayloadHandler handler = event.registrar("2");

        handler.registerInGameC2S(ThunderstrikeRangePacketC2S.class, ThunderstrikeRangePacketC2S.ID, ThunderstrikeRangePacketC2S.STREAM_CODEC);
        handler.registerInGameS2C(ThunderstrikePacketS2C.class, ThunderstrikePacketS2C.ID, ThunderstrikePacketS2C.STREAM_CODEC);
        // C2S
        handler.registerInGameC2S(SoulSkillUsePacketC2S.class, SoulSkillUsePacketC2S.ID, SoulSkillUsePacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SoulSkillIndexRequestPacketC2S.class, SoulSkillIndexRequestPacketC2S.ID, SoulSkillIndexRequestPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(ActivateSetBonusPacketC2S.class, ActivateSetBonusPacketC2S.ID, ActivateSetBonusPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SoulSkillRequestPacketC2S.class, SoulSkillRequestPacketC2S.ID, SoulSkillRequestPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(NPCDialogSessionPacketC2S.class, NPCDialogSessionPacketC2S.ID, NPCDialogSessionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(ApplySelectionPacketC2S.class, ApplySelectionPacketC2S.ID, ApplySelectionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(DyeMixPacketC2S.class, DyeMixPacketC2S.ID, DyeMixPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(ElectrifiedInputPacketC2S.class, ElectrifiedInputPacketC2S.ID, ElectrifiedInputPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(EmptyTargetSweepPacketC2S.class, EmptyTargetSweepPacketC2S.ID, EmptyTargetSweepPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(FlailControlPacketC2S.class, FlailControlPacketC2S.ID, FlailControlPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(GiveBannerPacketC2S.class, GiveBannerPacketC2S.ID, GiveBannerPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(HookThrowingPacketC2S.class, HookThrowingPacketC2S.ID, HookThrowingPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(InspectPacketC2S.class, InspectPacketC2S.ID, InspectPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(HouseSelectPacketC2S.class, HouseSelectPacketC2S.ID, HouseSelectPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(LeftClickItemActionPacketC2S.class, LeftClickItemActionPacketC2S.ID, LeftClickItemActionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(KeyRequestPacketC2S.class, KeyRequestPacketC2S.ID, KeyRequestPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(MountInputPacketC2S.class, MountInputPacketC2S.ID, MountInputPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(MountTogglePacketC2S.class, MountTogglePacketC2S.ID, MountTogglePacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(OpenMenuPacketC2S.class, OpenMenuPacketC2S.ID, OpenMenuPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(OpenNPCServicePacketC2S.class, OpenNPCServicePacketC2S.ID, OpenNPCServicePacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(RecipeTransferPacketC2S.class, RecipeTransferPacketC2S.ID, RecipeTransferPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SpearAttackPacketC2S.class, SpearAttackPacketC2S.ID, SpearAttackPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SwordProjectilePacketC2S.class, SwordProjectilePacketC2S.ID, SwordProjectilePacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SummonSkeletronPacketC2S.class, SummonSkeletronPacketC2S.ID, SummonSkeletronPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(WormholeToPlayerPacketC2S.class, WormholeToPlayerPacketC2S.ID, WormholeToPlayerPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(TeamSettingsPacketC2S.class, TeamSettingsPacketC2S.ID, TeamSettingsPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(WormholeRequestPlayerDataPacketC2S.class, WormholeRequestPlayerDataPacketC2S.ID, WormholeRequestPlayerDataPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(ShootPacketC2S.class, ShootPacketC2S.ID, ShootPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(YoyoControlPacketC2S.class, YoyoControlPacketC2S.ID, YoyoControlPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(WhipControlPacketC2S.class, WhipControlPacketC2S.ID, WhipControlPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(WhipPlaybackCompletePacketC2S.class, WhipPlaybackCompletePacketC2S.ID, WhipPlaybackCompletePacketC2S.STREAM_CODEC);
        // S2C
        handler.registerInGameS2C(LeftClickCooldownPacketS2C.class, LeftClickCooldownPacketS2C.ID, LeftClickCooldownPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(SoulSkillIndexSyncPacketS2C.class, SoulSkillIndexSyncPacketS2C.ID, SoulSkillIndexSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(SoulSkillSyncPacketS2C.class, SoulSkillSyncPacketS2C.ID, SoulSkillSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(SoulSkillUsePacketS2C.class, SoulSkillUsePacketS2C.ID, SoulSkillUsePacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(AchievementOffsetSyncPacketS2C.class, AchievementOffsetSyncPacketS2C.ID, AchievementOffsetSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(AchievementsDataSyncPacketS2C.class, AchievementsDataSyncPacketS2C.ID, AchievementsDataSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(AvailableHouseSelectPacketS2C.class, AvailableHouseSelectPacketS2C.ID, AvailableHouseSelectPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(HouseSelectionFeedbackPacketS2C.class, HouseSelectionFeedbackPacketS2C.ID, HouseSelectionFeedbackPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(BestiarySyncPacketS2C.class, BestiarySyncPacketS2C.ID, BestiarySyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(BossBarSyncPacketS2C.class, BossBarSyncPacketS2C.ID, BossBarSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(BulletImpactPacketS2C.class, BulletImpactPacketS2C.ID, BulletImpactPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(ArcSurgePacketS2C.class, ArcSurgePacketS2C.ID, ArcSurgePacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(BrushingColorPacketS2C.class, BrushingColorPacketS2C.ID, BrushingColorPacketS2C.STREAM_CODEC);
//        handler.registerInGameS2C(CompatibilitySyncPacketS2c.class, CompatibilitySyncPacketS2c.ID, CompatibilitySyncPacketS2c.STREAM_CODEC);
        handler.registerInGameS2C(DeathMotionPacketS2C.class, DeathMotionPacketS2C.ID, DeathMotionPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(EmpPulsePacketS2C.class, EmpPulsePacketS2C.ID, EmpPulsePacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(DragonChargePlayerConfigPacketS2C.class, DragonChargePlayerConfigPacketS2C.ID, DragonChargePlayerConfigPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(DropletsSyncPacketS2C.class, DropletsSyncPacketS2C.ID, DropletsSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(ExtraInventoryStackPacketS2C.class, ExtraInventoryStackPacketS2C.ID, ExtraInventoryStackPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(ExtraInventorySyncPacketS2C.class, ExtraInventorySyncPacketS2C.ID, ExtraInventorySyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(FishingPowerInfoPacketS2C.class, FishingPowerInfoPacketS2C.ID, FishingPowerInfoPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(FlushArmorSetBonusPacketS2C.class, FlushArmorSetBonusPacketS2C.ID, FlushArmorSetBonusPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(GameEventSyncPacketS2C.class, GameEventSyncPacketS2C.ID, GameEventSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(GlobalCloakSyncPacketS2C.class, GlobalCloakSyncPacketS2C.ID, GlobalCloakSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(GoblinArmyProgressPacketS2C.class, GoblinArmyProgressPacketS2C.ID, GoblinArmyProgressPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(KillBoardSyncPacketS2C.class, KillBoardSyncPacketS2C.ID, KillBoardSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(LucyTheAxeDialogPacketS2C.class, LucyTheAxeDialogPacketS2C.ID, LucyTheAxeDialogPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(ManaPacketS2C.class, ManaPacketS2C.ID, ManaPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(MeteoriteLocationPacketS2C.class, MeteoriteLocationPacketS2C.ID, MeteoriteLocationPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(OpenAnglerDialogPacketS2C.class, OpenAnglerDialogPacketS2C.ID, OpenAnglerDialogPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(OpenNPCDialogPacketS2C.class, OpenNPCDialogPacketS2C.ID, OpenNPCDialogPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(NPCDialogSyncPacketS2C.class, NPCDialogSyncPacketS2C.ID, NPCDialogSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(OpenSelectionsScreenPacketS2C.class, OpenSelectionsScreenPacketS2C.ID, OpenSelectionsScreenPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(PiggyBankTotalMoneyPacket.class, PiggyBankTotalMoneyPacket.ID, PiggyBankTotalMoneyPacket.STREAM_CODEC);
        handler.registerInGameS2C(VoidVaultSyncPacketS2C.class, VoidVaultSyncPacketS2C.ID, VoidVaultSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(PlayerDeathInfoPacketS2C.class, PlayerDeathInfoPacketS2C.ID, PlayerDeathInfoPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(RepeaterShootingPayloadS2C.class, RepeaterShootingPayloadS2C.ID, RepeaterShootingPayloadS2C.STREAM_CODEC);
        handler.registerInGameS2C(SecretFlagSyncPacketS2C.class, SecretFlagSyncPacketS2C.ID, SecretFlagSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(ShotFeedbackPacketS2C.class, ShotFeedbackPacketS2C.ID, ShotFeedbackPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(SyncEnemyBannerEntriesPacketS2C.class, SyncEnemyBannerEntriesPacketS2C.ID, SyncEnemyBannerEntriesPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(TerraStyleExplosionPacketS2C.class, TerraStyleExplosionPacketS2C.ID, TerraStyleExplosionPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(VisibilityPacketS2C.class, VisibilityPacketS2C.ID, VisibilityPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(WindSpeedPacketS2C.class, WindSpeedPacketS2C.ID, WindSpeedPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(WormholePlayerDataSyncPacketS2C.class, WormholePlayerDataSyncPacketS2C.ID, WormholePlayerDataSyncPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(SummonerBatchedParticlesS2C.class, SummonerBatchedParticlesS2C.ID, SummonerBatchedParticlesS2C.STREAM_CODEC);
        handler.registerInGameS2C(SummonerBatchedInfoS2C.class, SummonerBatchedInfoS2C.ID, SummonerBatchedInfoS2C.STREAM_CODEC);
        handler.registerInGameS2C(TeamPacketS2C.class, TeamPacketS2C.ID, TeamPacketS2C.STREAM_CODEC);
        handler.registerInGameS2C(MarkShimmerLakeMapPacketS2C.class, MarkShimmerLakeMapPacketS2C.ID, MarkShimmerLakeMapPacketS2C.STREAM_CODEC);

        // Bidirectional
        handler.registerInGameBidirectional(AskForSoftcorePacket.class, AskForSoftcorePacket.ID, AskForSoftcorePacket.STREAM_CODEC);

        // Configuration
//        handler.registerConfigurationTask(RequestAchievementsPacketS2C.class, RequestAchievementsPacketS2C.ID, RequestAchievementsPacketS2C.STREAM_CODEC);
//        handler.registerConfigurationTask(ReplyAchievementsPacketC2S.class, ReplyAchievementsPacketC2S.ID, ReplyAchievementsPacketC2S.STREAM_CODEC);
    }
}
