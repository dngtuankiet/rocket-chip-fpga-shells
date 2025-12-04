package sifive.fpgashells.shell.xilinx

import chisel3._
import chisel3.experimental.dataview._
import freechips.rocketchip.diplomacy._
import freechips.rocketchip.prci._
import org.chipsalliance.cde.config._
import sifive.fpgashells.clocks._
import sifive.fpgashells.ip.xilinx._
import sifive.fpgashells.shell._

// System Clock Overlay - 25MHz single-ended clock for KR260 on pin C3
// This will be passed through a clocking wizard to generate the system clock
// Note: Pin C3 is in HP Bank 66, which requires LVCMOS18 (not LVCMOS33)
class SysClockKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: ClockInputDesignInput, val shellInput: ClockInputShellInput)
  extends SingleEndedClockInputXilinxPlacedOverlay(name, designInput, shellInput)
{
  val node = shell { ClockSourceNode(freqMHz = 25, jitterPS = 50) }

  shell { InModuleBody {
    val clk: Clock = io
    shell.xdc.addPackagePin(clk, "C3")
    shell.xdc.addIOStandard(clk, "LVCMOS18")
  } }
}
class SysClockKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: ClockInputShellInput)(implicit val valName: ValName)
  extends ClockInputShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: ClockInputDesignInput) = new SysClockKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// SDIO/SPI Overlay for SD card interface
class SDIOKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: SPIDesignInput, val shellInput: SPIShellInput)
  extends SDIOXilinxPlacedOverlay(name, designInput, shellInput)
{
  shell { InModuleBody {
    val packagePinsWithPackageIOs = Seq(
      ("C11", IOPin(io.spi_clk)),
      ("E10", IOPin(io.spi_cs)),
      ("D10", IOPin(io.spi_dat(0))),
      ("B10", IOPin(io.spi_dat(1))),
      ("B11", IOPin(io.spi_dat(2))),
      ("H12", IOPin(io.spi_dat(3)))
    )

    packagePinsWithPackageIOs.foreach { case (pin, io) => {
      shell.xdc.addPackagePin(io, pin)
      shell.xdc.addIOStandard(io, "LVCMOS33")
      shell.xdc.addIOB(io)
    } }
    packagePinsWithPackageIOs.drop(1).foreach { case (pin, io) => {
      shell.xdc.addPullup(io)
    } }
  } }
}
class SDIOKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: SPIShellInput)(implicit val valName: ValName)
  extends SPIShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: SPIDesignInput) = new SDIOKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// UART Overlay
class UARTKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: UARTDesignInput, val shellInput: UARTShellInput)
  extends UARTXilinxPlacedOverlay(name, designInput, shellInput, false)
{
  shell { InModuleBody {
    val packagePinsWithPackageIOs = Seq(
      ("F12", IOPin(io.rxd)),
      ("G10", IOPin(io.txd))
    )

    packagePinsWithPackageIOs.foreach { case (pin, io) => {
      shell.xdc.addPackagePin(io, pin)
      shell.xdc.addIOStandard(io, "LVCMOS33")
      // shell.xdc.addIOB(io)
      // Note: IOB constraint removed to avoid DRC PDRC-248 error
      // UART RX has sampling logic that creates fanout, incompatible with IOB
    } }
  } }
}
class UARTKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: UARTShellInput)(implicit val valName: ValName)
  extends UARTShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: UARTDesignInput) = new UARTKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// LED Overlay
object LEDKR260PinConstraints {
  // KR260 has 2 user LEDs on these pins (Bank 66 - HP bank, requires LVCMOS18)
  val pins = Seq("F8", "E8") // UF1 - UF2 green LEDs
}
class LEDKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: LEDDesignInput, val shellInput: LEDShellInput)
  extends LEDXilinxPlacedOverlay(name, designInput, shellInput, packagePin = Some(LEDKR260PinConstraints.pins(shellInput.number)), ioStandard = "LVCMOS18")
class LEDKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: LEDShellInput)(implicit val valName: ValName)
  extends LEDShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: LEDDesignInput) = new LEDKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// Switch Overlay
object SwitchKR260PinConstraints {
  // Use upper PMOD2 for switches
  val pins = Seq("J11", "K13", "H11", "F12")
}
class SwitchKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: SwitchDesignInput, val shellInput: SwitchShellInput)
  extends SwitchXilinxPlacedOverlay(name, designInput, shellInput, packagePin = Some(SwitchKR260PinConstraints.pins(shellInput.number)))
class SwitchKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: SwitchShellInput)(implicit val valName: ValName)
  extends SwitchShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: SwitchDesignInput) = new SwitchKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// Button Overlay
object ButtonKR260PinConstraints {
  // Use upper PMOD3 for buttons
  val pins = Seq("AE12", "AG10","AF11")
}
class ButtonKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: ButtonDesignInput, val shellInput: ButtonShellInput)
  extends ButtonXilinxPlacedOverlay(name, designInput, shellInput, packagePin = Some(ButtonKR260PinConstraints.pins(shellInput.number)))
class ButtonKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: ButtonShellInput)(implicit val valName: ValName)
  extends ButtonShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: ButtonDesignInput) = new ButtonKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// JTAG Debug Overlay
class JTAGDebugKR260PlacedOverlay(val shell: KR260ShellBasicOverlays, name: String, val designInput: JTAGDebugDesignInput, val shellInput: JTAGDebugShellInput)
  extends JTAGDebugXilinxPlacedOverlay(name, designInput, shellInput)
{
  shell { InModuleBody {
    shell.sdc.addClock("JTCK", IOPin(io.jtag_TCK), 10)
    shell.sdc.addGroup(clocks = Seq("JTCK"))
    shell.xdc.clockDedicatedRouteFalse(IOPin(io.jtag_TCK))
    val packagePinsWithPackageIOs = Seq(
      ("R19", IOPin(io.jtag_TCK)),
      ("N21", IOPin(io.jtag_TMS)),
      ("R18", IOPin(io.jtag_TDI)),
      ("T21", IOPin(io.jtag_TDO)),
      ("F14", IOPin(io.srst_n))
    )

    packagePinsWithPackageIOs.foreach { case (pin, io) => {
      shell.xdc.addPackagePin(io, pin)
      shell.xdc.addIOStandard(io, "LVCMOS33")
      shell.xdc.addPullup(io)
    } }
  } }
}
class JTAGDebugKR260ShellPlacer(val shell: KR260ShellBasicOverlays, val shellInput: JTAGDebugShellInput)(implicit val valName: ValName)
  extends JTAGDebugShellPlacer[KR260ShellBasicOverlays] {
  def place(designInput: JTAGDebugDesignInput) = new JTAGDebugKR260PlacedOverlay(shell, valName.name, designInput, shellInput)
}

// Shell Basic Overlays
// Note: DDR overlay removed - KR260's 4GB DDR4 is connected to PS (Processing System), not PL
// To access DDR, integrate Zynq UltraScale+ MPSoC IP and use PS DDR controller
abstract class KR260ShellBasicOverlays()(implicit p: Parameters) extends UltraScaleShell {
  val sys_clock = Overlay(ClockInputOverlayKey, new SysClockKR260ShellPlacer(this, ClockInputShellInput()))
  val led       = Seq.tabulate(2)(i => Overlay(LEDOverlayKey, new LEDKR260ShellPlacer(this, LEDShellInput(color = "green", number = i))(valName = ValName(s"led_$i"))))
  val switch    = Seq.tabulate(4)(i => Overlay(SwitchOverlayKey, new SwitchKR260ShellPlacer(this, SwitchShellInput(number = i))(valName = ValName(s"switch_$i"))))
  val button    = Seq.tabulate(3)(i => Overlay(ButtonOverlayKey, new ButtonKR260ShellPlacer(this, ButtonShellInput(number = i))(valName = ValName(s"button_$i"))))
  val uart      = Overlay(UARTOverlayKey, new UARTKR260ShellPlacer(this, UARTShellInput()))
  val sdio      = Overlay(SPIOverlayKey, new SDIOKR260ShellPlacer(this, SPIShellInput()))
  val jtag      = Overlay(JTAGDebugOverlayKey, new JTAGDebugKR260ShellPlacer(this, JTAGDebugShellInput()))
}

// Main KR260 Shell
class KR260Shell()(implicit p: Parameters) extends KR260ShellBasicOverlays
{
  val resetPin = InModuleBody { Wire(Bool()) }
  val pllReset = InModuleBody { Wire(Bool()) }

  val topDesign = LazyModule(p(DesignKey)(designParameters))

  // Place the sys_clock at the Shell if the user didn't ask for it
  p(ClockInputOverlayKey).foreach(_.place(ClockInputDesignInput()))

  override lazy val module = new Impl
  class Impl extends LazyRawModuleImp(this) {
    override def provideImplicitClockToLazyChildren = true

    // KR260 Reset Button Configuration
    // KR260 doesn't have a dedicated reset button like Arty100T
    // Instead, use one of the PMOD pins as reset input
    // Pin assignment: AH12 (PMOD connector pin)
    // To change the pin, modify the addPackagePin line below
    val reset = IO(Input(Bool()))
    xdc.addPackagePin(reset, "AF11")
    xdc.addIOStandard(reset, "LVCMOS33")
    xdc.addPullup(reset) // Add pull-up so reset is inactive (high) by default

    val reset_ibuf = Module(new IBUF)
    reset_ibuf.io.I := reset
    val sysclk: Clock = sys_clock.get() match {
      case Some(x: SysClockKR260PlacedOverlay) => x.clock
    }
    val powerOnReset = PowerOnResetFPGAOnly(sysclk)
    sdc.addAsyncPath(Seq(powerOnReset))

    resetPin := reset_ibuf.io.O

    pllReset := (!reset_ibuf.io.O) || powerOnReset
  }
}

/*
   Copyright 2016 SiFive, Inc.

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/