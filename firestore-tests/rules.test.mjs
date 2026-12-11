import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, runTransaction, writeBatch, arrayUnion, arrayRemove, increment, deleteField, serverTimestamp, collection, addDoc, Timestamp, getDocs, query, where, orderBy, limit } from 'firebase/firestore';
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
const inMin = m => Timestamp.fromMillis(Date.now() + m*60*1000);
const lfg = (o) => ({ownerId:A,displayName:'A',game:'Valorant',gameMode:'Ranked',rank:'Gold',role:'Duelist',playersNeeded:2,note:'need 2',status:'active',createdAt:serverTimestamp(),expiresAt:inHours(2),...o});
const seedLfg = (uid, expiresAt) => env.withSecurityRulesDisabled(async c=>setDoc(doc(c.firestore(),`lfgPosts/${uid}`), lfg({ownerId:uid,expiresAt})));
await t('lfg create own post (app flow)', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({})), true);
await t('lfg read by signed-in user', getDoc(doc(db(B),'lfgPosts/aaa')), true);
await t('lfg read signed out', getDoc(doc(env.unauthenticatedContext().firestore(),'lfgPosts/aaa')), false);
await t('lfg replace while active denied', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({gameMode:'Casual'})), false);
await t('lfg end post by someone else', updateDoc(doc(db(B),'lfgPosts/aaa'),{expiresAt:serverTimestamp(),status:'ended'}), false);
await t('lfg end post with other changes', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:serverTimestamp(),note:'x'}), false);
await t('lfg end post with client time', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:inMin(1)}), false);
await t('lfg end post without status denied', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:serverTimestamp()}), false);
await t('lfg end post with wrong status', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:serverTimestamp(),status:'active'}), false);
await t('lfg end post (app flow)', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:serverTimestamp(),status:'ended'}), true);
await t('lfg end already ended post', updateDoc(doc(db(A),'lfgPosts/aaa'),{expiresAt:serverTimestamp(),status:'ended'}), false);
await t('lfg new post right after ending denied', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({})), false);
await seedLfg(A, inMin(-14));
await t('lfg new post 14 min after end denied', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({})), false);
await seedLfg(A, inMin(-16));
await t('lfg new post 16 min after end ok', setDoc(doc(db(A),'lfgPosts/aaa'), lfg({})), true);
await t('lfg delete own post denied', deleteDoc(doc(db(A),'lfgPosts/aaa')), false);
await t('lfg delete someone else post', deleteDoc(doc(db(B),'lfgPosts/aaa')), false);
await t('lfg post for someone else', setDoc(doc(db(B),'lfgPosts/aaa'), lfg({ownerId:B})), false);
await t('lfg ownerId must match doc id', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:A})), false);
await t('lfg expires after 2 hours denied', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,expiresAt:inHours(3)})), false);
await t('lfg already expired', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,expiresAt:inHours(-1)})), false);
await t('lfg bad game', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,game:'Dota'})), false);
await t('lfg too many players', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,playersNeeded:5})), false);
await t('lfg note too long', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,note:'x'.repeat(151)})), false);
await t('lfg new post as ended denied', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,status:'ended'})), false);
await t('lfg extra field', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B,email:'b@x.com'})), false);
await t('lfg 2 hour post ok', setDoc(doc(db(B),'lfgPosts/bbb'), lfg({ownerId:B})), true);
// conversations
await t('conversation spoof uids', setDoc(doc(db(C),'conversations/aaa_ccc'),{members:[A,C],user1Uid:C,user2Uid:A}), false);
await t('conversation create app flow', setDoc(doc(db(A),'conversations/aaa_bbb'),{members:[A,B],user1Uid:A,user1Name:'A',user2Uid:B,user2Name:'B',lastMessageSenderUid:A,updatedAt:serverTimestamp(),user2UnreadCount:increment(1)},{merge:true}), true);
await t('conversation update by B (app flow)', setDoc(doc(db(B),'conversations/aaa_bbb'),{members:[A,B],user1Uid:A,user1Name:'A',user2Uid:B,user2Name:'B',lastMessageSenderUid:B,user1UnreadCount:increment(1)},{merge:true}), true);
await t('conversation swap uids', updateDoc(doc(db(B),'conversations/aaa_bbb'),{user1Uid:B,user2Uid:A}), false);
await t('message as self', addDoc(collection(db(B),'conversations/aaa_bbb/days/d1/messages'),{sender:'user2',text:'hi'}), true);
// Delete chat (only for me): own deletedAt, server time
await t('delete chat: own deletedAt', updateDoc(doc(db(A),'conversations/aaa_bbb'),{user1DeletedAt:serverTimestamp(),user1UnreadCount:0}), true);
await t('delete chat: other player deletedAt denied', updateDoc(doc(db(A),'conversations/aaa_bbb'),{user2DeletedAt:serverTimestamp()}), false);
await t('delete chat: client time denied', updateDoc(doc(db(B),'conversations/aaa_bbb'),{user2DeletedAt:Timestamp.now()}), false);
await t('delete chat: send cannot change other deletedAt', setDoc(doc(db(B),'conversations/aaa_bbb'),{lastMessageSenderUid:B,user1UnreadCount:increment(1),user1DeletedAt:serverTimestamp()},{merge:true}), false);
await env.withSecurityRulesDisabled(async c=>{ await setDoc(doc(c.firestore(),'blocks/aaa_bbb'),{blockerUid:A,blockedUid:B}); });
await t('delete chat: still works when blocked', updateDoc(doc(db(B),'conversations/aaa_bbb'),{user2DeletedAt:serverTimestamp(),user2UnreadCount:0}), true);
await env.withSecurityRulesDisabled(async c=>{ await deleteDoc(doc(c.firestore(),'blocks/aaa_bbb')); });
await t('message as other', addDoc(collection(db(B),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:'hi'}), false);
// ---------- chat: friends only, message shape ----------
const long = n => 'x'.repeat(n);
await t('message 1000 chars ok', addDoc(collection(db(A),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:long(1000),createdAt:serverTimestamp()}), true);
await t('message 1001 chars denied', addDoc(collection(db(A),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:long(1001)}), false);
await t('empty message denied', addDoc(collection(db(A),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:''}), false);
await t('message extra field denied', addDoc(collection(db(A),'conversations/aaa_bbb/days/d1/messages'),{sender:'user1',text:'hi',imageUrl:'x'}), false);
await t('day doc write (friends, app flow)', setDoc(doc(db(A),'conversations/aaa_bbb/days/d1'),{date:'d1',lastMessage:'hi',updatedAt:serverTimestamp()},{merge:true}), true);
await t('day doc lastMessage too long denied', setDoc(doc(db(A),'conversations/aaa_bbb/days/d1'),{lastMessage:long(1001)},{merge:true}), false);
await t('non-friends create conversation denied', setDoc(doc(db(C),'conversations/bbb_ccc'),{members:[B,C],user1Uid:B,user2Uid:C,lastMessageSenderUid:C},{merge:true}), false);
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'conversations/bbb_ccc'),{members:[B,C],user1Uid:B,user2Uid:C,user2UnreadCount:3});
});
await t('non-friends send message denied', addDoc(collection(db(C),'conversations/bbb_ccc/days/d1/messages'),{sender:'user2',text:'spam'}), false);
await t('non-friends write day doc denied', setDoc(doc(db(C),'conversations/bbb_ccc/days/d1'),{lastMessage:'spam'},{merge:true}), false);
await t('non-friends bump other unread denied', updateDoc(doc(db(C),'conversations/bbb_ccc'),{user1UnreadCount:increment(1)}), false);
await t('non-friends mark own chat read ok', updateDoc(doc(db(C),'conversations/bbb_ccc'),{user2UnreadCount:0,user2LastReadAt:serverTimestamp()}), true);
await t('non-friends set own unread to 5 denied', updateDoc(doc(db(C),'conversations/bbb_ccc'),{user2UnreadCount:5}), false);
await t('non-friends can still read old chat', getDoc(doc(db(C),'conversations/bbb_ccc')), true);

// ---------- blocks ----------
const D='ddd', E='eee';
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'users/ddd'),{displayName:'D'}); await setDoc(doc(d,'users/eee'),{displayName:'E'});
  await setDoc(doc(d,'playerRequests/eee_ddd'),{fromUid:E,toUid:D,status:'pending'});
});
await t('block self denied', setDoc(doc(db(D),'blocks/ddd_ddd'),{blockerUid:D,blockedUid:D}), false);
await t('block as someone else denied', setDoc(doc(db(D),'blocks/eee_aaa'),{blockerUid:E,blockedUid:A}), false);
await t('block id mismatch denied', setDoc(doc(db(D),'blocks/ddd_aaa'),{blockerUid:D,blockedUid:E}), false);
await t('block extra field denied', setDoc(doc(db(D),'blocks/ddd_eee'),{blockerUid:D,blockedUid:E,note:'x'}), false);
await t('block transaction (app flow) ok', runTransaction(db(D), async tx=>{
  const friendRef=doc(db(D),'friends/ddd_eee'), incomingRef=doc(db(D),'playerRequests/eee_ddd'), blockRef=doc(db(D),'blocks/ddd_eee');
  await tx.get(friendRef); const inc=await tx.get(incomingRef);
  if (inc.exists() && inc.data().status==='pending') tx.update(incomingRef,{status:'declined'});
  tx.set(blockRef,{blockerUid:D,blockedUid:E,blockedName:'E',createdAt:serverTimestamp()});
}), true);
await t('blocked player can get the block', getDoc(doc(db(E),'blocks/ddd_eee')), true);
await t('stranger cannot get the block', getDoc(doc(db(A),'blocks/ddd_eee')), false);
await t('blocker lists own blocks', getDocs(query(collection(db(D),'blocks'),where('blockerUid','==',D))), true);
await t('blocked player cannot list blocker list', getDocs(query(collection(db(E),'blocks'),where('blockerUid','==',D))), false);
await t('blocked player resend request denied', updateDoc(doc(db(E),'playerRequests/eee_ddd'),{status:'pending'}), false);
await t('blocker new request to blocked denied', setDoc(doc(db(D),'playerRequests/ddd_eee'),{fromUid:D,toUid:E,status:'pending'}), false);
await env.withSecurityRulesDisabled(async c=>{ await setDoc(doc(c.firestore(),'playerRequests/eee_ddd'),{fromUid:E,toUid:D,status:'pending'}); });
await t('friendship while blocked denied', setDoc(doc(db(D),'friends/ddd_eee'),{members:[E,D],user1Uid:E,user2Uid:D}), false);
await t('blocked player cannot unblock', deleteDoc(doc(db(E),'blocks/ddd_eee')), false);
await t('blocker unblocks', deleteDoc(doc(db(D),'blocks/ddd_eee')), true);
await t('after unblock friendship allowed again', setDoc(doc(db(D),'friends/ddd_eee'),{members:[E,D],user1Uid:E,user2Uid:D}), true);

// ---------- block a friend: friendship stays, chat stops, unblock restores ----------
const F='fff', G='ggg';
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'friends/fff_ggg'),{members:[F,G],user1Uid:F,user2Uid:G});
  await setDoc(doc(d,'conversations/fff_ggg'),{members:[F,G],user1Uid:F,user2Uid:G,user1UnreadCount:0,user2UnreadCount:0});
});
await t('friends chat before block ok', addDoc(collection(db(G),'conversations/fff_ggg/days/d1/messages'),{sender:'user2',text:'hi',createdAt:serverTimestamp()}), true);
await t('block friend keeps friendship (app flow)', runTransaction(db(F), async tx=>{
  const incomingRef=doc(db(F),'playerRequests/ggg_fff'), blockRef=doc(db(F),'blocks/fff_ggg');
  await tx.get(incomingRef);
  tx.set(blockRef,{blockerUid:F,blockedUid:G,blockedName:'G',createdAt:serverTimestamp()});
}), true);
await t('friendship still exists after block', getDoc(doc(db(F),'friends/fff_ggg')).then(d=>{ if(!d.exists()) throw new Error('gone'); }), true);
await t('blocked friend message denied', addDoc(collection(db(G),'conversations/fff_ggg/days/d1/messages'),{sender:'user2',text:'hi',createdAt:serverTimestamp()}), false);
await t('blocker message denied', addDoc(collection(db(F),'conversations/fff_ggg/days/d1/messages'),{sender:'user1',text:'hi',createdAt:serverTimestamp()}), false);
await t('blocked friend day doc denied', setDoc(doc(db(G),'conversations/fff_ggg/days/d1'),{lastMessage:'hi'},{merge:true}), false);
await t('blocked friend bump unread denied', updateDoc(doc(db(G),'conversations/fff_ggg'),{user1UnreadCount:increment(1)}), false);
await t('blocked friend mark own read ok', updateDoc(doc(db(G),'conversations/fff_ggg'),{user2UnreadCount:0,user2LastReadAt:serverTimestamp()}), true);
await env.withSecurityRulesDisabled(async c=>{ await deleteDoc(doc(c.firestore(),'conversations/fff_ggg')); });
await t('blocked friend new conversation denied', setDoc(doc(db(G),'conversations/fff_ggg'),{members:[F,G],user1Uid:F,user2Uid:G,user1Name:'F',user2Name:'G'}), false);
await t('blocked friend request denied', setDoc(doc(db(G),'playerRequests/ggg_fff'),{fromUid:G,toUid:F,status:'pending'}), false);
await t('blocker unblocks friend', deleteDoc(doc(db(F),'blocks/fff_ggg')), true);
await t('after unblock new conversation ok', setDoc(doc(db(G),'conversations/fff_ggg'),{members:[F,G],user1Uid:F,user2Uid:G,user1Name:'F',user2Name:'G'}), true);
await t('after unblock message ok', addDoc(collection(db(G),'conversations/fff_ggg/days/d1/messages'),{sender:'user2',text:'back',createdAt:serverTimestamp()}), true);

// ---------- reports ----------
const rep = (o={}) => ({reporterUid:C,reportedUid:A,reportedName:'A',reason:'spam',details:'',source:'profile',status:'open',createdAt:serverTimestamp(),...o});
await t('report bad reason denied', setDoc(doc(db(C),'reports/ccc_aaa'),rep({reason:'ugly'})), false);
await t('report details too long denied', setDoc(doc(db(C),'reports/ccc_aaa'),rep({details:long(501)})), false);
await t('report as someone else denied', setDoc(doc(db(C),'reports/bbb_aaa'),rep({reporterUid:B})), false);
await t('report self denied', setDoc(doc(db(C),'reports/ccc_ccc'),rep({reportedUid:C})), false);
await t('report missing user denied', setDoc(doc(db(C),'reports/ccc_zzz'),rep({reportedUid:'zzz'})), false);
await t('report extra field denied', setDoc(doc(db(C),'reports/ccc_aaa'),rep({priority:'high'})), false);
await t('report ok', setDoc(doc(db(C),'reports/ccc_aaa'),rep({details:'sent spam links'})), true);
await t('report again (overwrite) denied', setDoc(doc(db(C),'reports/ccc_aaa'),rep({reason:'scam'})), false);
await t('reporter can check own report', getDoc(doc(db(C),'reports/ccc_aaa')), true);
await t('reported player cannot read report', getDoc(doc(db(A),'reports/ccc_aaa')), false);
await t('nobody can list reports', getDocs(collection(db(C),'reports')), false);
await t('reporter cannot delete report', deleteDoc(doc(db(C),'reports/ccc_aaa')), false);

// ---------- team chats (Message owner) ----------
{
const O='own1', Q='ask1', M='mem1', X='strg';
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'teams/tc1'),{teamId:'tc1',ownerId:O,memberIds:[O,M],teamName:'TC',maxPlayers:5,currentPlayers:2,status:'open'});
  await setDoc(doc(d,'teams/tc2'),{teamId:'tc2',ownerId:O,memberIds:[O],teamName:'TC2',maxPlayers:5,currentPlayers:1,status:'open'});
});
const newChat = (team, asker, o={}) => ({teamId:team,teamName:'TC',ownerUid:O,askerUid:asker,askerName:'Q',ownerUnreadCount:0,askerUnreadCount:0,askerStreak:0,createdAt:serverTimestamp(),updatedAt:serverTimestamp(),...o});
// send = message + chat summary in one batch (app flow)
let n=0;
async function send(user, chatId, text, patch){ const d=db(user); const id='m'+(++n);
  let cur; await env.withSecurityRulesDisabled(async c=>{ cur=(await getDoc(doc(c.firestore(),'teamChats/'+chatId))).data(); });
  const isAsker = user===cur.askerUid;
  const upd = isAsker
    ? {askerStreak:cur.askerStreak+1, ownerUnreadCount:cur.ownerUnreadCount+1, askerUnreadCount:0}
    : {askerStreak:0, askerUnreadCount:cur.askerUnreadCount+1, ownerUnreadCount:0};
  const b=writeBatch(d);
  b.set(doc(d,`teamChats/${chatId}/messages/${id}`),{senderUid:user,text,createdAt:serverTimestamp()});
  b.update(doc(d,'teamChats/'+chatId),{lastMessage:text,lastMessageId:id,lastSenderUid:user,updatedAt:serverTimestamp(),...upd,...(patch||{})});
  await b.commit();
}
await t('team chat: asker gets missing chat by id', getDoc(doc(db(Q),'teamChats/tc1_ask1')), true);
await t('team chat: stranger gets missing chat denied', getDoc(doc(db(X),'teamChats/tc1_ask1')), false);
await t('team chat: open as someone else denied', setDoc(doc(db(X),'teamChats/tc1_ask1'),newChat('tc1',Q)), false);
await t('team chat: wrong owner denied', setDoc(doc(db(Q),'teamChats/tc1_ask1'),newChat('tc1',Q,{ownerUid:X})), false);
await t('team chat: owner opens own team denied', setDoc(doc(db(O),'teamChats/tc1_own1'),newChat('tc1',O)), false);
await t('team chat: member opens denied', setDoc(doc(db(M),'teamChats/tc1_mem1'),newChat('tc1',M)), false);
await t('team chat: missing team denied', setDoc(doc(db(Q),'teamChats/nope_ask1'),newChat('nope',Q)), false);
await t('team chat: open with unread > 0 denied', setDoc(doc(db(Q),'teamChats/tc1_ask1'),newChat('tc1',Q,{ownerUnreadCount:5})), false);
await t('team chat: open extra field denied', setDoc(doc(db(Q),'teamChats/tc1_ask1'),newChat('tc1',Q,{x:1})), false);
await t('team chat: asker opens chat', setDoc(doc(db(Q),'teamChats/tc1_ask1'),newChat('tc1',Q)), true);
await t('team chat: owner gets chat', getDoc(doc(db(O),'teamChats/tc1_ask1')), true);
await t('team chat: stranger gets chat denied', getDoc(doc(db(X),'teamChats/tc1_ask1')), false);
await t('team chat: asker message 1', send(Q,'tc1_ask1','hi, can I join?'), true);
await t('team chat: asker message 2', send(Q,'tc1_ask1','I am gold'), true);
await t('team chat: asker message 3', send(Q,'tc1_ask1','please?'), true);
await t('team chat: asker message 4 denied (limit)', send(Q,'tc1_ask1','hello??'), false);
await t('team chat: message without summary denied', setDoc(doc(db(Q),'teamChats/tc1_ask1/messages/zz'),{senderUid:Q,text:'x',createdAt:serverTimestamp()}), false);
await t('team chat: summary reset streak without message denied', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerStreak:0}), false);
await t('team chat: owner raises asker unread by hand denied', updateDoc(doc(db(O),'teamChats/tc1_ask1'),{askerUnreadCount:9}), false);
await t('team chat: owner replies', send(O,'tc1_ask1','sure, add me'), true);
await t('team chat: asker can send again after reply', send(Q,'tc1_ask1','thanks!'), true);
await t('team chat: message as other sender denied', (async()=>{ const d=db(Q); const b=writeBatch(d);
  b.set(doc(d,'teamChats/tc1_ask1/messages/fake'),{senderUid:O,text:'x',createdAt:serverTimestamp()});
  b.update(doc(d,'teamChats/tc1_ask1'),{lastMessage:'x',lastMessageId:'fake',lastSenderUid:Q,updatedAt:serverTimestamp(),askerStreak:2,ownerUnreadCount:2,askerUnreadCount:0}); await b.commit();})(), false);
await t('team chat: 1001 chars denied', send(Q,'tc1_ask1','x'.repeat(1001)), false);
await t('team chat: owner marks read', updateDoc(doc(db(O),'teamChats/tc1_ask1'),{ownerUnreadCount:0,ownerLastReadAt:serverTimestamp()}), true);
await t('team chat: owner deletes chat for self', updateDoc(doc(db(O),'teamChats/tc1_ask1'),{ownerUnreadCount:0,ownerDeletedAt:serverTimestamp()}), true);
await t('team chat: asker deletes chat for self', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerUnreadCount:0,askerDeletedAt:serverTimestamp()}), true);
await t('team chat: delete for other side denied', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerUnreadCount:0,ownerDeletedAt:serverTimestamp()}), false);
await t('team chat: delete with client time denied', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerUnreadCount:0,askerDeletedAt:Timestamp.now()}), false);
await t('team chat: mark read to 3 denied', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerUnreadCount:3}), false);
await t('team chat: change owner denied', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{ownerUid:Q}), false);
await t('team chat: asker reads messages', getDocs(collection(db(Q),'teamChats/tc1_ask1/messages')), true);
await t('team chat: owner reads messages', getDocs(collection(db(O),'teamChats/tc1_ask1/messages')), true);
await t('team chat: stranger reads messages denied', getDocs(collection(db(X),'teamChats/tc1_ask1/messages')), false);
await t('team chat: asker lists own chats', getDocs(query(collection(db(Q),'teamChats'),where('askerUid','==',Q))), true);
await t('team chat: owner lists team inbox', getDocs(query(collection(db(O),'teamChats'),where('teamId','==','tc1'),where('ownerUid','==',O))), true);
await t('team chat: stranger lists all denied', getDocs(collection(db(X),'teamChats')), false);
await env.withSecurityRulesDisabled(async c=>{ await setDoc(doc(c.firestore(),'blocks/own1_ask1'),{blockerUid:O,blockedUid:Q}); });
await t('team chat: blocked asker cannot send', send(Q,'tc1_ask1','why?'), false);
await t('team chat: owner cannot send to blocked asker', send(O,'tc1_ask1','bye'), false);
await t('team chat: blocked asker cannot open other team chat', setDoc(doc(db(Q),'teamChats/tc2_ask1'),newChat('tc2',Q)), false);
await t('team chat: blocked asker still marks read', updateDoc(doc(db(Q),'teamChats/tc1_ask1'),{askerUnreadCount:0,askerLastReadAt:serverTimestamp()}), true);
await env.withSecurityRulesDisabled(async c=>{ await deleteDoc(doc(c.firestore(),'blocks/own1_ask1')); await deleteDoc(doc(c.firestore(),'teams/tc1')); });
await t('team chat: send after team deleted denied', send(Q,'tc1_ask1','still there?'), false);
await t('team chat: read after team deleted ok', getDocs(collection(db(Q),'teamChats/tc1_ask1/messages')), true);
}

// ---------- team group chats ----------
{
const O='gown', M='gmem', X='gout';
await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore();
  await setDoc(doc(d,'teams/gt1'),{teamId:'gt1',ownerId:O,memberIds:[O,M],teamName:'GT',maxPlayers:5,currentPlayers:2,status:'open'});
});
const msgs = (u,t='gt1') => collection(db(u),`teamGroupChats/${t}/messages`);
const gmsg = (u,o={}) => ({senderUid:u,text:'gg',createdAt:serverTimestamp(),...o});
await t('group chat: owner sends', addDoc(msgs(O),gmsg(O)), true);
await t('group chat: member sends', addDoc(msgs(M),gmsg(M,{text:'hi team'})), true);
await t('group chat: outsider sends denied', addDoc(msgs(X),gmsg(X)), false);
await t('group chat: send as someone else denied', addDoc(msgs(M),gmsg(O)), false);
await t('group chat: 1001 chars denied', addDoc(msgs(M),gmsg(M,{text:'x'.repeat(1001)})), false);
await t('group chat: empty text denied', addDoc(msgs(M),gmsg(M,{text:''})), false);
await t('group chat: extra field denied', addDoc(msgs(M),gmsg(M,{senderName:'M'})), false);
await t('group chat: client time denied', addDoc(msgs(M),gmsg(M,{createdAt:Timestamp.now()})), false);
await t('group chat: member reads latest messages', getDocs(query(msgs(M),orderBy('createdAt','desc'),limit(50))), true);
await t('group chat: owner reads messages', getDocs(msgs(O)), true);
await t('group chat: outsider reads denied', getDocs(msgs(X)), false);
let gid; await env.withSecurityRulesDisabled(async c=>{ gid=(await getDocs(collection(c.firestore(),'teamGroupChats/gt1/messages'))).docs[0].id; });
await t('group chat: edit message denied', updateDoc(doc(db(M),`teamGroupChats/gt1/messages/${gid}`),{text:'edited'}), false);
await t('group chat: member deletes message denied', deleteDoc(doc(db(M),`teamGroupChats/gt1/messages/${gid}`)), false);
await t('group chat: outsider deletes message denied', deleteDoc(doc(db(X),`teamGroupChats/gt1/messages/${gid}`)), false);
const rd = (u,who=u) => doc(db(u),`teamGroupChats/gt1/reads/${who}`);
await t('group chat: member saves last read', setDoc(rd(M),{lastReadAt:serverTimestamp()}), true);
await t('group chat: member updates last read', setDoc(rd(M),{lastReadAt:serverTimestamp()}), true);
await t('group chat: member reads own last read', getDoc(rd(M)), true);
await t('group chat: read other last read denied', getDoc(rd(O,M)), false);
await t('group chat: write other last read denied', setDoc(rd(O,M),{lastReadAt:serverTimestamp()}), false);
await t('group chat: last read with client time denied', setDoc(rd(M),{lastReadAt:Timestamp.fromDate(new Date(2000,0,1))}), false);
await t('group chat: last read extra field denied', setDoc(rd(M),{lastReadAt:serverTimestamp(),x:1}), false);
await t('group chat: outsider saves last read denied', setDoc(rd(X),{lastReadAt:serverTimestamp()}), false);
await env.withSecurityRulesDisabled(async c=>{ await updateDoc(doc(c.firestore(),'teams/gt1'),{memberIds:[O],currentPlayers:1}); });
await t('group chat: removed member reads denied', getDocs(msgs(M)), false);
await t('group chat: removed member sends denied', addDoc(msgs(M),gmsg(M)), false);
await t('group chat: owner still sends', addDoc(msgs(O),gmsg(O)), true);
await env.withSecurityRulesDisabled(async c=>{ await updateDoc(doc(c.firestore(),'teams/gt1'),{memberIds:[O,M],currentPlayers:2}); });
await t('group chat: rejoined member reads history', getDocs(msgs(M)), true);
await t('group chat: member lists all last reads denied', getDocs(collection(db(M),'teamGroupChats/gt1/reads')), false);
await t('group chat: member deletes own last read denied', deleteDoc(rd(M)), false);
await t('group chat: owner lists all last reads (G6)', getDocs(collection(db(O),'teamGroupChats/gt1/reads')), true);
{ // G5 + G7: owner deletes the whole chat in one batch, before the team
  await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore(); const b=writeBatch(d);
    for(let i=0;i<398;i++) b.set(doc(collection(d,'teamGroupChats/gt1/messages')),{senderUid:M,text:'m'+i,createdAt:Timestamp.now()});
    await b.commit(); });
  const ms=(await getDocs(msgs(O))).docs, rs=(await getDocs(collection(db(O),'teamGroupChats/gt1/reads'))).docs;
  const b=writeBatch(db(O)); [...ms,...rs].slice(0,400).forEach(x=>b.delete(x.ref));
  await t(`group chat: owner batch-deletes ${Math.min(400,ms.length+rs.length)} chat docs (G5, G7)`, b.commit(), true);
  const left=[...ms,...rs].slice(400); const b2=writeBatch(db(O)); left.forEach(x=>b2.delete(x.ref));
  await t('group chat: owner deletes the rest', b2.commit(), true);
}
let lateId; await env.withSecurityRulesDisabled(async c=>{ const d=c.firestore(); await setDoc(doc(d,'teamGroupChats/gt1/reads/gmem'),{lastReadAt:Timestamp.now()}); lateId=(await addDoc(collection(d,'teamGroupChats/gt1/messages'),{senderUid:M,text:'x',createdAt:Timestamp.now()})).id; await deleteDoc(doc(d,'teams/gt1')); });
await t('group chat: delete message after team deleted denied', deleteDoc(doc(db(O),`teamGroupChats/gt1/messages/${lateId}`)), false);
await t('group chat: delete last read after team deleted denied', deleteDoc(rd(O,M)), false);
await t('group chat: list reads after team deleted denied', getDocs(collection(db(O),'teamGroupChats/gt1/reads')), false);
await t('group chat: read after team deleted denied', getDocs(msgs(O)), false);
await t('group chat: send after team deleted denied', addDoc(msgs(O),gmsg(O)), false);
}

console.log(`\n${pass} passed, ${fail} failed`);
await env.cleanup(); process.exit(fail?1:0);
