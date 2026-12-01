import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, runTransaction, writeBatch, arrayUnion, arrayRemove, increment, deleteField, serverTimestamp, collection, addDoc, Timestamp } from 'firebase/firestore';
import fs from 'fs';
const env = await initializeTestEnvironment({ projectId: 'demo-gtf', firestore: { rules: fs.readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 } });
const A='aaa', B='bbb', C='ccc';
const cache={}; const db = u => (cache[u] ||= env.authenticatedContext(u).firestore());
let pass=0, fail=0;
async function t(name, p, expectOk){ try{ await (expectOk?assertSucceeds(p):assertFails(p)); pass++; console.log('ok  ',name);}catch(e){fail++; console.log('FAIL',name, e.message.slice(0,200));} }
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'users/aaa'),{uid:A,email:'a@x.com',displayName:'A'});
  await setDoc(doc(d,'playerRequests/bbb_aaa'),{fromUid:B,toUid:A,status:'pending'});
  await setDoc(doc(d,'teams/t1'),{teamId:'t1',ownerId:A,maxPlayers:5,currentPlayers:1,memberIds:[A],status:'open',teamName:'T'});
  await setDoc(doc(d,'teams/t1/joinRequests/bbb'),{teamId:'t1',ownerId:A,requesterId:B,status:'pending'});
  await setDoc(doc(d,'teams/t1/joinRequests/ccc'),{teamId:'t1',ownerId:A,requesterId:C,status:'pending'});
});
// users
await t('user profile online update (removes legacy email)', updateDoc(doc(db(A),'users/aaa'),{isOnline:true,lastSeen:serverTimestamp(),email:deleteField()}), true);
await t('user profile save without email', setDoc(doc(db(A),'users/aaa'),{displayName:'A2',email:deleteField()},{merge:true}), true);
await t('user cannot store email', setDoc(doc(db(A),'users/aaa'),{email:'new@x.com'},{merge:true}), false);
await t('new user profile with email denied', setDoc(doc(db(C),'users/ccc'),{uid:C,email:'c@x.com'}), false);
await t('new user profile ok', setDoc(doc(db(C),'users/ccc'),{uid:C,displayName:'C'}), true);
// friends
await t('stranger fake friendship', setDoc(doc(db(C),'friends/aaa_ccc'),{members:[A,C],user1Uid:A,user2Uid:C}), false);
await t('sender self-creates friendship', setDoc(doc(db(B),'friends/aaa_bbb'),{members:[B,A],user1Uid:B,user2Uid:A}), false);
await t('receiver accepts -> friendship', setDoc(doc(db(A),'friends/aaa_bbb'),{members:[B,A],user1Uid:B,user1Name:'B',user2Uid:A,user2Name:'A',createdAt:serverTimestamp()}), true);
await t('then request accepted', updateDoc(doc(db(A),'playerRequests/bbb_aaa'),{status:'accepted'}), true);
// friend requests
await t('get missing request (own id)', getDoc(doc(db(C),'playerRequests/ccc_aaa')), true);
await t('get missing friendship (own id)', getDoc(doc(db(C),'friends/aaa_ccc')), true);
await t('get someone else request id', getDoc(doc(db(C),'playerRequests/aaa_bbb')), false);
await t('request to existing friend denied', setDoc(doc(db(A),'playerRequests/aaa_bbb'),{fromUid:A,toUid:B,status:'pending'}), false);
await t('new request ok', setDoc(doc(db(C),'playerRequests/ccc_aaa'),{fromUid:C,toUid:A,status:'pending'}), true);
await t('resend while pending denied', setDoc(doc(db(C),'playerRequests/ccc_aaa'),{fromUid:C,toUid:A,status:'pending'}), false);
await t('crossed request denied', setDoc(doc(db(A),'playerRequests/aaa_ccc'),{fromUid:A,toUid:C,status:'pending'}), false);
await t('request id must match uids', setDoc(doc(db(C),'playerRequests/ccc_zzz'),{fromUid:C,toUid:'yyy',status:'pending'}), false);
await t('receiver declines', updateDoc(doc(db(A),'playerRequests/ccc_aaa'),{status:'declined'}), true);
await t('request after decline (other way) ok', setDoc(doc(db(A),'playerRequests/aaa_ccc'),{fromUid:A,toUid:C,status:'pending'}), true);
await t('resend after decline while crossed pending denied', updateDoc(doc(db(C),'playerRequests/ccc_aaa'),{status:'pending'}), false);
// teams
await t('owner edit team info', updateDoc(doc(db(A),'teams/t1'),{teamName:'New',about:'x',days:['Mon']}), true);
await t('owner sets memberIds freely', updateDoc(doc(db(A),'teams/t1'),{memberIds:[A,C,'x','y','z','w'],currentPlayers:6}), false);
await t('owner adds member w/o request', setDoc(doc(db(A),'teams/t1/members/zzz'),{userId:'zzz',role:'member'}), false);
await t('accept join transaction (app flow)', runTransaction(db(A), async tx=>{
  const teamRef=doc(db(A),'teams/t1'), reqRef=doc(db(A),'teams/t1/joinRequests/bbb'), memRef=doc(db(A),'teams/t1/members/bbb');
  await tx.get(teamRef); await tx.get(reqRef); await tx.get(memRef);
  tx.set(memRef,{userId:B,role:'member',joinedAt:serverTimestamp()});
  tx.update(teamRef,{memberIds:arrayUnion(B),currentPlayers:increment(1)});
  tx.update(reqRef,{status:'accepted'});
}), true);
await t('deny join request', updateDoc(doc(db(A),'teams/t1/joinRequests/ccc'),{status:'denied'}), true);
await t('accept without adding member', env.withSecurityRulesDisabled(async c=>setDoc(doc(c.firestore(),'teams/t1/joinRequests/ccc'),{teamId:'t1',ownerId:A,requesterId:C,status:'pending'})).then(()=>updateDoc(doc(db(A),'teams/t1/joinRequests/ccc'),{status:'accepted'})), false);
// full team
await env.withSecurityRulesDisabled(async c=>{ await setDoc(doc(c.firestore(),'teams/t2'),{teamId:'t2',ownerId:A,maxPlayers:5,currentPlayers:5,memberIds:[A,'p','q','r','s'],status:'open',teamName:'T2'});
 await setDoc(doc(c.firestore(),'teams/t2/joinRequests/ccc'),{teamId:'t2',ownerId:A,requesterId:C,status:'pending'});});
await t('accept into full team', runTransaction(db(A), async tx=>{
  const teamRef=doc(db(A),'teams/t2'), reqRef=doc(db(A),'teams/t2/joinRequests/ccc'), memRef=doc(db(A),'teams/t2/members/ccc');
  await tx.get(teamRef);
  tx.set(memRef,{userId:C,role:'member'}); tx.update(teamRef,{memberIds:arrayUnion(C),currentPlayers:increment(1)}); tx.update(reqRef,{status:'accepted'});
}), false);
// create team (app flow)
await t('create team batch', (async()=>{ const d=db(C); const b=writeBatch(d); b.set(doc(d,'teams/t3'),{teamId:'t3',teamName:'C team',ownerId:C,maxPlayers:5,currentPlayers:1,memberIds:[C],status:'open',createdAt:serverTimestamp()}); b.set(doc(d,'teams/t3/members/ccc'),{userId:C,role:'owner'}); await b.commit();})(), true);
// leave / remove / delete team
const seedTeam = async (id, members) => env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,`teams/${id}`),{teamId:id,ownerId:A,maxPlayers:5,currentPlayers:members.length,memberIds:members,status:'open',teamName:id});
  for (const m of members) await setDoc(doc(d,`teams/${id}/members/${m}`),{userId:m,role:m===A?'owner':'member'});
  for (const m of members.filter(x=>x!==A)) await setDoc(doc(d,`teams/${id}/joinRequests/${m}`),{teamId:id,ownerId:A,requesterId:m,status:'accepted'});
});
const removeFlow = (who, id, uid) => runTransaction(db(who), async tx=>{
  const teamRef=doc(db(who),`teams/${id}`), reqRef=doc(db(who),`teams/${id}/joinRequests/${uid}`);
  await tx.get(teamRef); const r=await tx.get(reqRef);
  tx.update(teamRef,{memberIds:arrayRemove(uid),currentPlayers:increment(-1)});
  tx.delete(doc(db(who),`teams/${id}/members/${uid}`));
  if (r.exists()) tx.delete(reqRef);
});
await seedTeam('L1',[A,B,C]);
await t('member leaves team (app flow)', removeFlow(B,'L1',B), true);
await t('left member can request again', setDoc(doc(db(B),'teams/L1/joinRequests/bbb'),{teamId:'L1',ownerId:A,requesterId:B,status:'pending'}), true);
await t('member cannot remove another member', removeFlow(C,'L1',A), false);
await seedTeam('L2',[A,B,C]);
await t('member cannot remove someone else', removeFlow(B,'L2',C), false);
await t('leave without deleting member doc', updateDoc(doc(db(B),'teams/L2'),{memberIds:arrayRemove(B),currentPlayers:increment(-1)}), false);
await t('leave but keep count', runTransaction(db(B), async tx=>{ const r=doc(db(B),'teams/L2'); await tx.get(r); tx.update(r,{memberIds:arrayRemove(B)}); tx.delete(doc(db(B),'teams/L2/members/bbb')); }), false);
await t('delete own member doc while still listed', deleteDoc(doc(db(B),'teams/L2/members/bbb')), false);
await t('owner removes a member (app flow)', removeFlow(A,'L2',C), true);
await t('owner cannot remove themselves', removeFlow(A,'L2',A), false);
await t('stranger cannot remove a member', removeFlow('zzz','L2',B), false);
await seedTeam('L3',[A,B]);
await t('non-owner cannot delete team', (async()=>{ const d=db(B); const b=writeBatch(d); b.delete(doc(d,'teams/L3/members/aaa')); b.delete(doc(d,'teams/L3/members/bbb')); b.delete(doc(d,'teams/L3/joinRequests/bbb')); b.delete(doc(d,'teams/L3')); await b.commit(); })(), false);
await t('owner deletes team with members and requests (app flow)', (async()=>{ const d=db(A); const b=writeBatch(d); b.delete(doc(d,'teams/L3/members/aaa')); b.delete(doc(d,'teams/L3/members/bbb')); b.delete(doc(d,'teams/L3/joinRequests/bbb')); b.delete(doc(d,'teams/L3')); await b.commit(); })(), true);
await seedTeam('L4',[A,B]);
await t('owner cannot delete a join request of a current member', deleteDoc(doc(db(A),'teams/L4/joinRequests/bbb')), false);
// LFG posts
const inHours = h => Timestamp.fromMillis(Date.now() + h*3600*1000);
const lfg = (o) => ({ownerId:A,displayName:'A',game:'Valorant',gameMode:'Ranked',rank:'Gold',role:'Duelist',playersNeeded:2,note:'need 2',createdAt:serverTimestamp(),expiresAt:inHours(3),...o});
await t('lfg create own post (app flow)', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({})), true);
await t('lfg replace own post', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({gameMode:'Casual',expiresAt:inHours(6)})), true);
await t('lfg read by signed-in user', getDoc(doc(db(B),'lfgPosts/aaa')), true);
await t('lfg read signed out', getDoc(doc(env.unauthenticatedContext().firestore(),'lfgPosts/aaa')), false);
await t('lfg post for someone else', setDoc(doc(db(B),'lfgPosts/aaa'), lfg({ownerId:B})), false);
await t('lfg ownerId must match doc id', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:A})), false);
await t('lfg expires too late', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,expiresAt:inHours(24)})), false);
await t('lfg already expired', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,expiresAt:inHours(-1)})), false);
await t('lfg bad game', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,game:'Dota'})), false);
await t('lfg too many players', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,playersNeeded:5})), false);
await t('lfg note too long', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,note:'x'.repeat(151)})), false);
await t('lfg extra field', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,email:'b@x.com'})), false);
await t('lfg delete someone else post', deleteDoc(doc(db(B),'lfgPosts/aaa')), false);
await t('lfg delete own post', deleteDoc(doc(db(A),'lfgPosts/aaa')), true);
// conversations
await t('conversation spoof uids', setDoc(doc(db(C),'conversations/aaa_ccc'),{members:[A,C],user1Uid:C,user2Uid:A}), false);
await t('conversation create app flow', setDoc(doc(db(A),'conversations/aaa_bbb'),{members:[A,B],user1Uid:A,user1Name:'A',user2Uid:B,user2Name:'B',lastMessageSenderUid:A,updatedAt:serverTimestamp(),user2UnreadCount:increment(1)},{merge:true}), true);
await t('conversation update by B (app flow)', setDoc(doc(db(B),'conversations/aaa_bbb'),{members:[A,B],user1Uid:A,user1Name:'A',user2Uid:B,user2Name:'B',lastMessageSenderUid:B,user1UnreadCount:increment(1)},{merge:true}), true);
await t('conversation swap uids', updateDoc(doc(db(B),'conversations/aaa_bbb'),{user1Uid:B,user2Uid:A}), false);
await t('message as self', addDoc(collection(db(B),'conversations/aaa_bbb/days/d1/messages'),{sender:'user2',text:'hi'}), true);
await t('message as other', addDoc(collection(db(B),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:'hi'}), false);
console.log(`\n${pass} passed, ${fail} failed`);
await env.cleanup(); process.exit(fail?1:0);
