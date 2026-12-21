import org.arl.fjage.*
import org.arl.fjage.param.Parameter
import org.arl.unet.*
import org.arl.unet.mac.*
import org.arl.unet.phy.*
import groovy.transform.CompileStatic

@CompileStatic
class SlottedAlohaMac extends UnetAgent {

  AgentID phy
  long slotUs = 0          // slot duration in microseconds (phy.time units)
  long nextSlotUs = 0      // earliest slot start not yet reserved on this node
  boolean busy = false

  @Override void setup() {
    register Services.MAC
    // enable request startTime
    register MacCapability.TIMED_RESERVATION
  }

  @Override void startup() {
    phy = agentForService(Services.PHYSICAL)
    float frameDuration = (float)get(phy, Physical.DATA, PhysicalChannelParam.frameDuration)
    slotUs = Math.round(frameDuration * 1e6D) + Math.round(slotGuardTime * 1e6D)
  }

  @Override
  Message processRequest(Message msg) {
    switch (msg) {
      // https://unetstack.net/api/org/arl/unet/mac/ReservationReq.html
      case ReservationReq:
        ReservationReq req = (ReservationReq)msg
        if (req.duration <= 0) return new RefuseRsp(req, 'Bad reservation duration')
        long nowUs = ((Number)get(phy, PhysicalParam.time)).longValue()
        long earliestUs = Math.max(nowUs, nextSlotUs)
        if (req.startTime != null) earliestUs = Math.max(earliestUs, req.startTime)
        long slotStartUs = Math.floorDiv(earliestUs + slotUs - 1, slotUs) * slotUs
        nextSlotUs = slotStartUs + slotUs
        long delayMs = Math.round((slotStartUs - nowUs) / 1000.0D)
        long durationMs = Math.round(1000D * req.duration)
        ReservationStatusNtf startNtf = new ReservationStatusNtf(
          recipient: req.sender, inReplyTo: req.messageID, to: req.to,
          status: ReservationStatus.START)
        ReservationStatusNtf endNtf = new ReservationStatusNtf(
          recipient: req.sender, inReplyTo: req.messageID, to: req.to,
          status: ReservationStatus.END)
        // non-blocking: schedule START and END notifications
        // https://unetstack.net/handbook/401_agents.html#behaviors
        add new WakerBehavior(delayMs, {               // START at slot boundary
          send startNtf
          busy = true
          add new WakerBehavior(durationMs, { send endNtf; busy = false })
        })
        return new ReservationRsp(req)
      case TxAckReq:
        // https://unetstack.net/api/org/arl/unet/mac/MacCapability.html
        // requires MacCapability.RELIABILITY, not registered in setup()
        return new RefuseRsp(msg, 'Not supported MacCapability')
      case ReservationCancelReq:
      case ReservationAcceptReq:
        // unimplemented
        return new RefuseRsp(msg, 'Not supported')
    }
    return null
  }

  @Override
  List<Parameter> getParameterList() {
    return allOf(MacParam, Param)
  }

  enum Param implements Parameter { slotGuardTime }

  float slotGuardTime = 0.1               // guard band per slot, seconds
  final int reservationPayloadSize = 0
  final int ackPayloadSize = 0
  final float maxReservationDuration = Float.POSITIVE_INFINITY

  boolean getChannelBusy() { return busy }

  float getRecommendedReservationDuration() {        // one frame per reservation
    return (float)get(phy, Physical.DATA, PhysicalChannelParam.frameDuration)
  }

}
