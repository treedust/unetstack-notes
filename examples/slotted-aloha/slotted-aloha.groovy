import org.arl.fjage.*
import org.arl.unet.*
import org.arl.unet.sim.*
import org.arl.unet.sim.channels.*

platform = RealTimePlatform

channel.model = ProtocolChannelModel

def scriptDir = new File(this.class.protectionDomain.codeSource.location.toURI()).parent
def stack = new File(scriptDir, 'setup-slotted.groovy').absolutePath
def nodes = [1, 2, 3]
def arrivalRate = 0.5               // packets/sec per node

simulate {
  nodes.each { myAddr ->
    def myNode = node "N$myAddr", address: myAddr,
      location: [0.km, 0.km, -15.m],
      web: 8080 + myAddr, api: 1100 + myAddr,
      stack: stack
    println "Node $myAddr shell: http://localhost:${8080 + myAddr}"
    myNode.startup = {
      def dg = agentForService(Services.DATAGRAM)
      add new PoissonBehavior((long)(1000/arrivalRate), {
        def dst = rnditem(nodes - myAddr)
        dg << new DatagramReq(to: dst, protocol: Protocol.USER, data: 'x'.bytes)
      })
    }
  }
}
