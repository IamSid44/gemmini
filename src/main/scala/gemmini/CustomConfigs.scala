package gemmini

import org.chipsalliance.cde.config.{Config, Parameters}
import chisel3._
import freechips.rocketchip.diplomacy.LazyModule
import freechips.rocketchip.subsystem.SystemBusKey
import freechips.rocketchip.tile.BuildRoCC


object GemminiCustomConfigs {
  // Default configurations
  val defaultConfig = GemminiConfigs.defaultConfig
  val defaultFpConfig = GemminiFPConfigs.defaultFPConfig

  // Create your own configs here
  val baselineInferenceConfig = defaultConfig.copy(
    has_training_convs = false,
  )

  val highPerfInferenceConfig = defaultConfig.copy(
    meshRows = 32,
    meshColumns = 32,

    has_training_convs = false,

    sp_capacity = CapacityInKilobytes(512),
    acc_capacity = CapacityInKilobytes(128),
  )

  val trainingConfig = defaultFpConfig.copy(
    inputType = Float(expWidth = 8, sigWidth = 24),
    accType = Float(expWidth = 8, sigWidth = 24),

    meshRows = 8,
    meshColumns = 8,

    has_training_convs = true,
    has_max_pool =  false,

    sp_capacity = CapacityInKilobytes(512),
    acc_capacity = CapacityInKilobytes(128),
  )

  val ibertInferenceConfig = defaultConfig.copy(
    has_training_convs = false,
    has_max_pool =  false,
    has_normalizations = true,

    acc_capacity = CapacityInKilobytes(128),
  )

  // Small 8x8 OS-only config for baseline testing
  val small8x8Config = defaultConfig.copy(
    meshRows = 8,
    meshColumns = 8,
    dataflow = Dataflow.OS,
    sp_capacity = CapacityInKilobytes(64),
    acc_capacity = CapacityInKilobytes(16),
    has_training_convs = false,
    has_max_pool = false,
  )

  // Non-square 8x4 OS-only config for fast iteration testing
  val test8x4Config = defaultConfig.copy(
    meshRows = 8,
    meshColumns = 4,
    dataflow = Dataflow.OS,
    sp_capacity = CapacityInKilobytes(64),
    acc_capacity = CapacityInKilobytes(16),
    has_training_convs = false,
    has_max_pool = false,
  )

  // Production non-square 64x12 OS-only config for TernaryLM
  // SP needs: (ACC_TILES + 2) * DIM rows. ACC_TILES = 1024/64 = 16 -> SP needs >= 18*64 = 1152 rows
  // 128KB SP -> 512 rows/bank * 4 banks = 2048 rows -> 30 usable tiles >= 16 ACC tiles ✓
  val os64x12Config = defaultConfig.copy(
    meshRows = 64,
    meshColumns = 12,
    dataflow = Dataflow.OS,
    sp_capacity = CapacityInKilobytes(128),
    acc_capacity = CapacityInKilobytes(48),
    has_training_convs = false,
    has_max_pool = false,
  )

  // Square 32x32 OS-only config for comparison testing (Phase 0.5+)
  // sp_bank_entries  = 128KB*8 / (4*32*8)   = 1024 = 2^10 ✓  (isPow2 + divisible by 32)
  // acc_bank_entries = 64KB*8  / (2*32*32)  =  256 = 2^8  ✓  (isPow2 + divisible by 32)
  // Note: acc_capacity must be 64KB (not 48KB) so acc_bank_entries is a power of 2
  val square32x32Config = defaultConfig.copy(
    meshRows = 32,
    meshColumns = 32,
    dataflow = Dataflow.OS,
    sp_capacity = CapacityInKilobytes(128),
    acc_capacity = CapacityInKilobytes(64),
    has_training_convs = false,
    has_max_pool = false,
  )

  // Specify which of your custom configs you want to build here
  val customConfig = os64x12Config
}


class GemminiCustomConfig[T <: Data : Arithmetic, U <: Data, V <: Data](
  gemminiConfig: GemminiArrayConfig[T,U,V] = GemminiCustomConfigs.customConfig
) extends Config((site, here, up) => {
  case BuildRoCC => up(BuildRoCC) ++ Seq(
    (p: Parameters) => {
      implicit val q = p
      val gemmini = LazyModule(new Gemmini(gemminiConfig))
      gemmini
    }
  )
})

class GemminiSquareConfig[T <: Data : Arithmetic, U <: Data, V <: Data](
  gemminiConfig: GemminiArrayConfig[T,U,V] = GemminiCustomConfigs.square32x32Config
) extends Config((site, here, up) => {
  case BuildRoCC => up(BuildRoCC) ++ Seq(
    (p: Parameters) => {
      implicit val q = p
      val gemmini = LazyModule(new Gemmini(gemminiConfig))
      gemmini
    }
  )
})

